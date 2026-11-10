package com.example.aulamobile.firebase

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) do Room para realizar operações SQL no banco de dados local SQLite.
 */
@Dao
interface SavedMovieDao {

    /** Observa em tempo real todos os filmes e séries do banco local. */
    @Query("SELECT * FROM saved_movies ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<SavedMovieEntity>>

    /** Insere ou atualiza um item no banco de dados local. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movie: SavedMovieEntity)

    /** Insere ou atualiza uma lista inteira de itens no banco de dados local. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movies: List<SavedMovieEntity>)

    /** Deleta um item específico pelo seu ID no banco de dados local. */
    @Query("DELETE FROM saved_movies WHERE id = :id")
    suspend fun deleteById(id: Int)

    /** Limpa toda a tabela local. */
    @Query("DELETE FROM saved_movies")
    suspend fun clearAll()
}
