package com.github.mytv.music.aggregate

import com.github.mytv.music.data.MusicRepository
import com.github.mytv.music.data.Song
import com.github.mytv.music.data.lx.LxPlatform
import com.github.mytv.music.data.native.AudioQuality
import com.github.mytv.music.data.native.AudioQualityOption
import com.github.mytv.music.data.native.MeasuredStream
import com.github.mytv.music.data.native.PlayableStream
import com.github.mytv.music.data.native.StreamMeter
import com.github.mytv.music.data.native.inferAudioQuality
import com.github.mytv.music.data.native.toAudioQuality
import com.github.mytv.music.playback.ActualAudioFormat
import com.github.mytv.music.playback.inferQuality
import com.github.mytv.music.playback.qualityExt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Collections

/** 当前来源里一条已经取到地址的流。探测地址只用于展示；选中后还会按同一来源和档位准备播放。 */
data class ResolvedStreamOption(
    val id: String,
    val requested: AudioQuality,
    val actual: AudioQuality,
    val label: String,
    val song: Song,
    val stream: PlayableStream,
    val resolvedAt: Long,
    val isDefault: Boolean = false,
)

/** 只在 ViewModel 内存里保存。open 只控制面板，不影响后台正在完成的切档。 */
/** 一个平台在下载面板中已实际解析成功的音质档位；失败档位不会进入 options。 */
data class DownloadSourceOptions(
    val source: TrackSource,
    val options: List<ResolvedStreamOption> = emptyList(),
    val loading: Boolean = false,
    val error: String = "",
)

/** 下载面板独立状态；不与当前播放音质面板共享切档状态。 */
data class DownloadPickerState(
    val open: Boolean = false,
    val track: CanonicalTrack? = null,
    val groups: List<DownloadSourceOptions> = emptyList(),
    val loading: Boolean = false,
    val error: String = "",
    val generation: Int = 0,
    val playingId: String = "",
    val downloadingId: String = "",
)

data class QualityPickerState(
    val open: Boolean = false,
    val queueId: Int = 0,
    val index: Int = -1,
    val mediaId: String = "",
    val sourceKey: String = "",
    val track: CanonicalTrack? = null,
    val source: TrackSource? = null,
    val defaultOption: ResolvedStreamOption? = null,
    val options: List<ResolvedStreamOption> = emptyList(),
    val currentId: String = "",
    val loading: Boolean = false,
    val resolved: Boolean = false,
    val switchingId: String = "",
    val error: String = "",
    val generation: Int = 0,
) {
    val currentOption: ResolvedStreamOption?
        get() = options.firstOrNull { it.id == currentId } ?: defaultOption

    fun matches(queueId: Int, mediaId: String, sourceKey: String): Boolean =
        this.queueId == queueId && this.mediaId == mediaId && this.sourceKey == sourceKey
}

/**
 * 当前曲音质：平台能力表只提供候选，真正的列表必须逐曲取流成功后才保留。
 * 这里不调用 SourceResolver，因此没有自动匹配、锁档回 Auto 或跨平台故障转移。
 */
class CurrentQualityResolver(
    private val repository: MusicRepository,
    private val cookies: () -> Map<String, String>,
    private val workDir: () -> File,
    private val timeoutMs: Long = 8_000L,
    private val clock: () -> Long = System::currentTimeMillis,
    /** 面板每一行都按播放地址实测格式与码率；不注入时（单测）沿用平台声明值。 */
    private val meter: StreamMeter? = null,
) {
    fun defaultOption(
        source: TrackSource,
        currentSong: Song,
        requested: AudioQuality,
        preview: Boolean,
        decoded: ActualAudioFormat? = null,
    ): ResolvedStreamOption {
        val hasMetadata = currentSong.bitrate > 0 || currentSong.ext.equals("flac", true) || currentSong.ext.equals("wav", true)
        val inferred = inferAudioQuality("", currentSong.ext, currentSong.bitrate, emptyMap())
        val declared = AudioQuality.normalize(source.actualQuality)?.takeUnless { it == AudioQuality.Auto }
        // 播放器报上来的真实格式优先；歌曲元数据只是标称值，洛雪这类源经常标得比实际流高
        val measured = decoded?.inferQuality()
        val actual = when {
            preview -> AudioQuality.Preview
            measured != null -> measured
            declared != null -> declared
            hasMetadata -> inferred
            requested != AudioQuality.Auto -> requested
            else -> inferred
        }
        val stream = PlayableStream(
            url = currentSong.url,
            ext = decoded?.qualityExt.orEmpty().ifBlank { currentSong.ext },
            bitrate = decoded?.bitrateKbps?.takeIf { it > 0 } ?: currentSong.bitrate,
            level = actual.id,
            preview = preview,
            extra = currentSong.extra,
        )
        return ResolvedStreamOption(
            id = qualitySourceKey(source) + "|default",
            requested = requested,
            actual = actual,
            label = actual.displayLabel,
            song = currentSong,
            stream = stream,
            resolvedAt = clock(),
            isDefault = true,
        )
    }

    suspend fun resolve(
        track: CanonicalTrack,
        source: TrackSource,
        default: ResolvedStreamOption,
        allowPreview: Boolean,
        preferVerifiedOverDefault: Boolean = false,
        probeMissingQualityTiers: Boolean = false,
    ): List<ResolvedStreamOption> {
        val startedAt = clock()
        // 部分平台的「账号音质能力」接口依赖固定探测曲，偶发空结果/慢响应不能让整张音质表消失。
        // 先短时间取平台声明档位；没有结果时用通用候选对当前歌曲逐档实测，最终仍只显示成功的流。
        val discoveryBudget = minOf(CAPABILITY_DISCOVERY_TIMEOUT_MS, (timeoutMs / 2).coerceAtLeast(1L))
        val discovered = withTimeoutOrNull(discoveryBudget) {
            runCatching { candidateOptions(track, source) }.getOrElse { error ->
                if (error is CancellationException) throw error
                emptyList()
            }
        }.orEmpty()
        // 能力表通常来自固定探测曲，不能代表当前曲目：例如测试曲只有 MP3，
        // 当前歌曲却可能有 FLAC。能力表用于优先探测，缺失档位仍逐曲尝试通用候选。
        val candidatePool = if (probeMissingQualityTiers) {
            discovered + FALLBACK_QUALITY_CANDIDATES
        } else {
            discovered.ifEmpty { FALLBACK_QUALITY_CANDIDATES }
        }
        val candidates = candidatePool
            .filter { it.value != AudioQuality.Auto }
            .filter { it.value != AudioQuality.Preview || allowPreview || default.actual == AudioQuality.Preview }
            .distinctBy { it.value }
        if (candidates.isEmpty()) return listOf(default)

        val discoveredLadder = discovered.takeIf { it.isNotEmpty() }?.let {
            runCatching { com.github.mytv.music.data.native.AudioQualityLadder.of(it) }.getOrNull()
        }
        val fallbackLadder = com.github.mytv.music.data.native.AudioQualityLadder.of(FALLBACK_QUALITY_CANDIDATES)
        val found = Collections.synchronizedList(mutableListOf<ResolvedStreamOption>())
        val remaining = (timeoutMs - (clock() - startedAt)).coerceAtLeast(1L)
        val semaphore = Semaphore(3)
        withTimeoutOrNull(remaining) {
            coroutineScope {
                candidates.map { candidate ->
                    async {
                        semaphore.withPermit {
                            probe(track, source, candidate, allowPreview, discoveredLadder, fallbackLadder)?.let(found::add)
                        }
                    }
                }.awaitAll()
            }
        }
        return mergeOptions(default, candidates, found, preferVerifiedOverDefault)
    }

    /**
     * 下载面板专用解析：不依赖当前播放器，也不把仅有平台标称、但没有真实 URL 的音质显示为可用。
     * 试听流一律排除；每个平台独立调用，单个平台失败不会影响其他平台。
     */
    suspend fun resolveDownloadOptions(track: CanonicalTrack, source: TrackSource): DownloadSourceOptions {
        return try {
            val default = defaultOption(
                source = source,
                currentSong = source.song,
                requested = AudioQuality.Auto,
                preview = source.isPreview,
            )
            // 下载只接受逐档探测成功的地址。defaultOption 来自搜索结果/歌曲元数据，
            // 它可能只是 Auto 播放地址，不能因元数据标成 FLAC 就当作无损下载。
            val options = resolve(
                track = track,
                source = source,
                default = default,
                allowPreview = false,
                preferVerifiedOverDefault = true,
                probeMissingQualityTiers = true,
            ).filter { !it.isDefault && it.requested != AudioQuality.Auto }
                .filter { it.stream.url.isNotBlank() && !it.stream.preview }
                .distinctBy { it.requested.id to it.stream.url }
            DownloadSourceOptions(source = source, options = options)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            DownloadSourceOptions(source = source, error = error.message?.takeIf { it.isNotBlank() } ?: "音质解析失败")
        }
    }

    /** 点中后才做解密、清单落盘等完整准备；旧流在此期间继续播放。 */
    suspend fun prepare(
        track: CanonicalTrack,
        source: TrackSource,
        option: ResolvedStreamOption,
    ): ResolvedStreamOption {
        val custom = source.providerId == LxPlatform.PROVIDER_ID
        val cookie = cookies()[source.providerId].orEmpty()
        val resolvedSong: Song
        val stream: PlayableStream
        if (custom) {
            val result = repository.playableLxStream(customSongs(track, source), option.requested)
                ?: throw IllegalStateException("当前自定义音源没有返回这一档")
            resolvedSong = result.song
            stream = result.stream
        } else {
            resolvedSong = source.song
            // Auto 也不能让 NativeProvider 默认实现复用列表里的旧 URL；过期恢复必须重新取当前来源。
            stream = repository.playableStream(source.song.copy(url = ""), cookie, workDir(), option.requested)
        }
        if (stream.url.isBlank()) throw IllegalStateException("这一档没有返回播放地址")
        // 重新取流后再次实测文件头/码率。不能只信平台声明的 level：
        // 某些接口会把请求档位原样回填到 level，却实际返回 MP3。
        val measured = meter?.measure(stream.url, resolvedSong.duration)
        val streamExt = stream.ext.ifBlank { com.github.mytv.music.data.native.extensionFromUrl(stream.url) }
        val declared = AudioQuality.normalize(stream.level)
            ?.takeUnless { it == AudioQuality.Auto || it == AudioQuality.Preview }
        val measuredQuality = measured?.toAudioQuality()
        val actual = when {
            measuredQuality != null -> measuredQuality
            measured != null -> declared ?: option.actual
            streamExt.isNotBlank() || stream.bitrate > 0 ->
                inferAudioQuality("", streamExt, stream.bitrate, emptyMap())
            else -> declared ?: option.actual
        }
        val ladderOptions = runCatching { candidateOptions(track, source) }.getOrElse { error ->
            if (error is CancellationException) throw error
            emptyList()
        }
        // 能力接口为空或没有列出请求档时，仍使用通用音质阶梯核验，不能因此放过 MP3 降档。
        val advertisedLadder = ladderOptions.takeIf { it.isNotEmpty() }?.let {
            runCatching { com.github.mytv.music.data.native.AudioQualityLadder.of(it) }.getOrNull()
        }
        val ladder = advertisedLadder?.takeIf { it.supports(option.requested) }
            ?: com.github.mytv.music.data.native.AudioQualityLadder.of(FALLBACK_QUALITY_CANDIDATES)
        if (option.requested != AudioQuality.Auto && option.requested != AudioQuality.Preview &&
            ladder.supports(option.requested) && !ladder.atLeast(actual, option.requested)
        ) {
            throw IllegalStateException(
                "${source.providerId} 未能提供${option.requested.displayLabel}，实际返回${actual.displayLabel}"
            )
        }
        if (actual == AudioQuality.Preview || stream.preview) {
            throw IllegalStateException("平台返回的是试听片段，不能作为整曲下载")
        }
        return option.copy(
            actual = actual,
            label = actual.displayLabel,
            song = resolvedSong,
            stream = stream.copy(
                ext = measured?.ext?.ifBlank { streamExt } ?: streamExt,
                bitrate = measured?.bitrateKbps?.takeIf { it > 0 } ?: stream.bitrate,
                level = actual.id,
            ),
            resolvedAt = clock(),
        )
    }

    private suspend fun candidateOptions(track: CanonicalTrack, source: TrackSource): List<AudioQualityOption> {
        if (source.providerId == LxPlatform.PROVIDER_ID) return LX_QUALITY_CANDIDATES
        return repository.availableQualityOptions(source.providerId, cookies()[source.providerId].orEmpty())
    }

    private suspend fun probe(
        track: CanonicalTrack,
        source: TrackSource,
        candidate: AudioQualityOption,
        allowPreview: Boolean,
        discoveredLadder: com.github.mytv.music.data.native.AudioQualityLadder?,
        fallbackLadder: com.github.mytv.music.data.native.AudioQualityLadder,
    ): ResolvedStreamOption? {
        val custom = source.providerId == LxPlatform.PROVIDER_ID
        val resolvedSong: Song
        val stream: PlayableStream
        try {
            if (custom) {
                val result = repository.playableLxStream(customSongs(track, source), candidate.value) ?: return null
                resolvedSong = result.song
                stream = result.stream
            } else {
                resolvedSong = source.song
                stream = repository.probeStream(
                    source.song,
                    cookies()[source.providerId].orEmpty(),
                    workDir(),
                    candidate.value,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            return null
        }
        if (stream.url.isBlank()) return null
        if (stream.preview && !allowPreview) return null
        val claimed = AudioQuality.normalize(stream.level)?.takeUnless { it == AudioQuality.Auto } ?: candidate.value
        // 平台/脚本给的档名只是它自己说的：逐档实测文件头和码率，实测优先
        val measured = if (meter != null && !stream.preview) {
            try {
                meter.measure(stream.url, resolvedSong.duration.takeIf { it > 0 } ?: source.song.duration)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
        val actual = measured?.measurementQuality(claimed) ?: claimed
        // 优先用平台自己的阶梯比较（保留杜比/母带等私有档位语义）；
        // 当前曲的实际档位不在平台固定能力表时，再用通用阶梯判断，不把“未列出”误判为不可用。
        val meetsRequested = when {
            discoveredLadder?.supports(candidate.value) == true &&
                discoveredLadder.supports(actual) -> discoveredLadder.atLeast(actual, candidate.value)
            fallbackLadder.supports(candidate.value) && fallbackLadder.supports(actual) ->
                fallbackLadder.atLeast(actual, candidate.value)
            actual == candidate.value -> true
            else -> false
        }
        if (!meetsRequested) return null
        val label = if (actual == candidate.value) candidate.label else actual.displayLabel
        val resolvedStream = measured?.let {
            stream.copy(
                ext = it.ext.ifBlank { stream.ext },
                bitrate = it.bitrateKbps.takeIf { value -> value > 0 } ?: stream.bitrate,
            )
        } ?: stream
        return ResolvedStreamOption(
            id = qualitySourceKey(source) + "|" + candidate.value.id,
            requested = candidate.value,
            actual = actual,
            label = label,
            song = resolvedSong,
            stream = resolvedStream.copy(level = actual.id),
            resolvedAt = clock(),
        )
    }

    /** 杜比/全景声类档位本身就是有损容器，码率不能把它降成普通档；其余档位一律以实测为准。 */
    private fun MeasuredStream.measurementQuality(claimed: AudioQuality): AudioQuality? =
        if (claimed in IMMERSIVE_QUALITIES) null else toAudioQuality()

    private fun mergeOptions(
        default: ResolvedStreamOption,
        candidates: List<AudioQualityOption>,
        found: List<ResolvedStreamOption>,
        preferVerifiedOverDefault: Boolean,
    ): List<ResolvedStreamOption> {
        val merged = LinkedHashMap<AudioQuality, ResolvedStreamOption>()
        merged[default.actual] = default
        found.forEach { option ->
            val existing = merged[option.actual]
            when {
                existing == null -> merged[option.actual] = option
                // 下载候选必须使用逐档探测的真实地址；普通播放音质面板保留原有默认流行为。
                existing.isDefault && preferVerifiedOverDefault -> merged[option.actual] = option
                existing.isDefault -> merged[option.actual] = existing.copy(
                    label = option.label,
                    requested = option.requested,
                )
            }
        }
        // 不沿用“平台能力表”原始顺序排序：该表可能只列出 MP3 档，
        // 逐曲探测补出的无损档必须排在有损档前面。
        return merged.values.sortedWith(
            compareBy<ResolvedStreamOption> { qualityRank(it.actual) }
                .thenByDescending { it.stream.bitrate },
        )
    }

    private fun qualityRank(quality: AudioQuality): Int = when (quality) {
        AudioQuality.Master -> 0
        AudioQuality.HiRes -> 1
        AudioQuality.Lossless -> 2
        AudioQuality.Ultra, AudioQuality.Atmos51, AudioQuality.Atmos,
        AudioQuality.Vivid, AudioQuality.Spatial -> 3
        AudioQuality.High -> 4
        AudioQuality.Higher -> 5
        AudioQuality.Standard -> 6
        AudioQuality.Low -> 7
        AudioQuality.Preview -> 8
        AudioQuality.Auto -> 9
    }

    private fun customSongs(track: CanonicalTrack, source: TrackSource): List<Song> {
        val songs = track.sources.asSequence()
            .filter { repository.supportsCustomSource(it.providerId) }
            .sortedWith(compareByDescending<TrackSource> { it.matchScore }.thenByDescending { it.song.bitrate })
            .distinctBy { it.song.key }
            .map { it.song }
            .toList()
        return songs.ifEmpty { listOf(source.song) }
    }

    companion object {
        private const val CAPABILITY_DISCOVERY_TIMEOUT_MS = 2_500L
        private val FALLBACK_QUALITY_CANDIDATES = listOf(
            AudioQualityOption(AudioQuality.HiRes, AudioQuality.HiRes.displayLabel),
            AudioQualityOption(AudioQuality.Lossless, AudioQuality.Lossless.displayLabel),
            AudioQualityOption(AudioQuality.High, AudioQuality.High.displayLabel),
            AudioQualityOption(AudioQuality.Higher, AudioQuality.Higher.displayLabel),
            AudioQualityOption(AudioQuality.Standard, AudioQuality.Standard.displayLabel),
        )

        fun qualitySourceKey(source: TrackSource): String =
            source.providerId + ":" + source.resolutionKey.ifBlank { source.song.key }

        private val IMMERSIVE_QUALITIES = setOf(
            AudioQuality.Spatial,
            AudioQuality.Vivid,
            AudioQuality.Atmos,
            AudioQuality.Atmos51,
        )

        private val LX_QUALITY_CANDIDATES = listOf(
            AudioQualityOption(AudioQuality.Master, AudioQuality.Master.displayLabel),
            AudioQualityOption(AudioQuality.Atmos, AudioQuality.Atmos.displayLabel),
            AudioQualityOption(AudioQuality.HiRes, AudioQuality.HiRes.displayLabel),
            AudioQualityOption(AudioQuality.Lossless, AudioQuality.Lossless.displayLabel),
            AudioQualityOption(AudioQuality.High, AudioQuality.High.displayLabel),
            AudioQualityOption(AudioQuality.Higher, AudioQuality.Higher.displayLabel),
            AudioQualityOption(AudioQuality.Standard, AudioQuality.Standard.displayLabel),
        )
    }
}
