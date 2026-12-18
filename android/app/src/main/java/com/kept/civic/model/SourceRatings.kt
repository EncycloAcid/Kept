package com.kept.civic.model

import java.net.URI
import java.security.MessageDigest
import java.util.Locale

/** One answer on one rating question. [tier] 0 is the best answer, 2 the most serious concern. */
interface RatingChoice {
    val value: String
    val label: String
    val tier: Int
}

enum class RelevanceChoice(override val value: String, override val label: String, override val tier: Int) : RatingChoice {
    RELEVANT("relevant", "Relevant", 0),
    PARTLY("partly", "Partly relevant", 1),
    NOT_RELEVANT("not_relevant", "Not relevant", 2),
}

enum class ContextChoice(override val value: String, override val label: String, override val tier: Int) : RatingChoice {
    FULL("full", "Full context", 0),
    NEEDS_CONTEXT("needs_context", "Needs context", 1),
    MISLEADING("misleading", "Misleading", 2),
}

enum class AccuracyChoice(override val value: String, override val label: String, override val tier: Int) : RatingChoice {
    ACCURATE("accurate", "Accurate", 0),
    PARTLY("partly", "Partly accurate", 1),
    INACCURATE("inaccurate", "Inaccurate", 2),
}

/** The three separate questions people answer about a source. */
enum class RatingDimension(val title: String, val question: String, val choices: List<RatingChoice>) {
    RELEVANCE("Relevance", "Does it support what it's attached to?", RelevanceChoice.entries),
    CONTEXT("Context", "Does it give the full picture?", ContextChoice.entries),
    ACCURACY("Accuracy", "Are its facts right?", AccuracyChoice.entries),
    ;

    fun choiceFor(value: String): RatingChoice? = choices.firstOrNull { it.value == value }
}

/** One person's rating of one source in one story. Stored at source_ratings/{promiseId}_{sourceKey}_{uid}. */
data class SourceRating(
    val id: String,
    val promiseId: String,
    val sourceKey: String,
    val sourceUrl: String,
    val ownerId: String,
    val relevance: String,
    val context: String,
    val accuracy: String,
    /** A link to the original report this source is based on, or "". */
    val basedOnUrl: String,
    val createdAt: String,
    val updatedAt: String,
) {
    fun valueFor(dimension: RatingDimension): String = when (dimension) {
        RatingDimension.RELEVANCE -> relevance
        RatingDimension.CONTEXT -> context
        RatingDimension.ACCURACY -> accuracy
    }

    val isEmpty: Boolean
        get() = relevance.isEmpty() && context.isEmpty() && accuracy.isEmpty() && basedOnUrl.isEmpty()
}

/** Stable keys for links, so the same article gets one set of ratings however it was pasted. */
object SourceKeys {
    private val trackingParams = Regex("^(utm_.*|fbclid|gclid|dclid|mc_cid|mc_eid|cmpid|smid|smtyp|ref|ref_src|cid|_ga|igshid)$")

    fun normalize(url: String): String {
        val raw = url.trim()
        val uri = runCatching { URI(raw) }.getOrNull() ?: return raw.lowercase(Locale.US)
        val host = (uri.host ?: return raw.lowercase(Locale.US)).lowercase(Locale.US).removePrefix("www.")
        val path = (uri.rawPath ?: "").trimEnd('/')
        val query = uri.rawQuery
            ?.split('&')
            ?.filter { it.isNotBlank() && !trackingParams.matches(it.substringBefore('=').lowercase(Locale.US)) }
            ?.joinToString("&")
            .orEmpty()
        return buildString {
            append("https://").append(host).append(path)
            if (query.isNotEmpty()) append('?').append(query)
        }
    }

    /** 20 hex characters of SHA-256 over the normalized link. */
    fun key(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(normalize(url).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(20)
    }

    fun ratingDocId(promiseId: String, url: String, uid: String): String = "${promiseId}_${key(url)}_$uid"
}
