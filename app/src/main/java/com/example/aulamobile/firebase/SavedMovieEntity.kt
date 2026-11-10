package com.example.aulamobile.firebase

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidade Room representando a tabela local 'saved_movies' no banco de dados relacional SQLite do dispositivo.
 */
@Entity(tableName = "saved_movies")
data class SavedMovieEntity(
    @PrimaryKey val id: Int = 0,
    val title: String = "",
    val posterPath: String? = null,
    val overview: String? = null,
    val status: String = "VAI_ASSISTIR",
    val favorite: Boolean = false,
    val rating: Float = 0f,
    val comment: String = "",
    val runtime: Int = 0,
    val isSeries: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
) {
    /** Converte a entidade de banco local Room para o modelo de domínio do aplicativo. */
    fun toSavedMovie(): SavedMovie = SavedMovie(
        id = id,
        title = title,
        posterPath = posterPath,
        overview = overview,
        status = status,
        favorite = favorite,
        rating = rating,
        comment = comment,
        runtime = runtime,
        isSeries = isSeries,
        addedAt = addedAt
    )
}

/** Converte o modelo de domínio para a entidade Room do banco SQLite local. */
fun SavedMovie.toEntity(): SavedMovieEntity = SavedMovieEntity(
    id = id,
    title = title,
    posterPath = posterPath,
    overview = overview,
    status = status,
    favorite = favorite,
    rating = rating,
    comment = comment,
    runtime = runtime,
    isSeries = isSeries,
    addedAt = addedAt
)
