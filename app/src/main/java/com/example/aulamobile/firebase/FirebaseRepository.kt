package com.example.aulamobile.firebase

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Repositório Híbrido (Room Local SQLite + Firebase Firestore Nuvem).
 * 
 * Funcionalidade Offline-First:
 * - A UI lê os dados **instantaneamente** do banco de dados local **Room** (sem latência de rede).
 * - O repositório sincroniza em segundo plano com a nuvem no **Firebase Firestore**.
 */
class FirebaseRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val dao by lazy {
        runCatching {
            val context = FirebaseApp.getInstance().applicationContext
            AppDatabase.getInstance(context).savedMovieDao()
        }.getOrNull()
    }
    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    /**
     * Emite um Flow com o UID do usuário atual sempre que o estado da autenticação mudar.
     */
    private fun authState(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Observa os filmes e séries salvos.
     * Retorna a lista vinda do banco local **Room (SQLite)** de forma instantânea
     * e sincroniza com o **Firestore** em segundo plano.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSaved(): Flow<List<SavedMovie>> = authState().flatMapLatest { uid ->
        if (uid == null) {
            // Se o usuário deslogar, limpa a tabela local do Room e emite lista vazia
            repositoryScope.launch {
                runCatching { dao?.clearAll() }
            }
            flowOf(emptyList())
        } else {
            // Sincronização em segundo plano do Firestore para o Room
            val cloudFlow = callbackFlow {
                val reg = db.collection("users").document(uid).collection("movies")
                    .addSnapshotListener { snap, err ->
                        if (err == null && snap != null) {
                            val cloudMovies = snap.toObjects(SavedMovie::class.java)
                            trySend(cloudMovies)
                            repositoryScope.launch {
                                runCatching { dao?.insertAll(cloudMovies.map { it.toEntity() }) }
                            }
                        }
                    }
                awaitClose { reg.remove() }
            }

            // Se o Room estiver disponível, lê da tabela local Room; caso contrário, lê do Firestore
            val localDao = dao
            if (localDao != null) {
                localDao.observeAll().map { entities ->
                    entities.map { it.toSavedMovie() }
                }
            } else {
                cloudFlow
            }
        }
    }

    /** Referência para a coleção do Firestore do usuário autenticado. */
    private fun userMoviesCollection() = db.collection("users")
        .document(auth.currentUser!!.uid).collection("movies")

    /**
     * Salva o filme/série localmente no banco Room imediatamente e atualiza o Firestore em nuvem.
     */
    suspend fun save(m: SavedMovie) {
        // 1. Salva imediatamente no banco local Room (Resposta instantânea na tela)
        runCatching { dao?.insert(m.toEntity()) }

        // 2. Sincroniza na nuvem com o Firebase Firestore
        if (auth.currentUser != null) {
            runCatching {
                userMoviesCollection().document(m.id.toString()).set(m).await()
            }
        }
    }

    /**
     * Remove o filme/série localmente do banco Room imediatamente e deleta do Firestore em nuvem.
     */
    suspend fun remove(id: Int) {
        // 1. Deleta imediatamente do banco local Room
        runCatching { dao?.deleteById(id) }

        // 2. Deleta na nuvem do Firebase Firestore
        if (auth.currentUser != null) {
            runCatching {
                userMoviesCollection().document(id.toString()).delete().await()
            }
        }
    }
}
