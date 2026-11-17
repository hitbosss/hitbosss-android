package com.hitbosss.domain.model

data class UserProfile(
    val id: String,
    val fullName: String,
    val username: String,
    val description: String?,
    val profilePicUrl: String?,
    val coverPicUrl: String?,
    val countryCode: String?,
    val measurementSystem: String?,
    val socialNetworks: List<SocialNetwork>,
    val participations: List<Participation>,
)

data class SocialNetwork(
    val name: String,
    val url: String,
    val username: String,
)

data class Participation(
    val exercise: String,
    val sport: String,
    val context: String,
    val hitId: Int?,
    val maxLift: Measurement?,
    val performedAt: Double, // segundo del vídeo a buscar (seek)
    val createdAt: Long,     // timestamp del hit -> fecha mostrada
    val videoUrl: String?,
    val wilksScore: Double?,
    val levelWeight: String?,
    val levelWilks: String?,
    val position: Int?,
)
