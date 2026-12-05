package tachiyomi.domain.updates.model

enum class UpdateErrorCategory {
    CLOUDFLARE,
    SOURCE_UNAVAILABLE,
    SOURCE_ERROR,
    NETWORK,
    RATE_LIMIT,
    APP_STORAGE,
    OTHER,
}
