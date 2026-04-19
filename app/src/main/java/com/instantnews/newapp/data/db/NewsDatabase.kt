package com.instantnews.newapp.data.db

import androidx.room.*
import com.instantnews.newapp.data.model.Article
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(article: Article)

    @Query("DELETE FROM saved_articles WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("SELECT * FROM saved_articles ORDER BY savedAt DESC")
    fun getAll(): Flow<List<Article>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_articles WHERE url = :url)")
    fun isSaved(url: String): Flow<Boolean>

    @Query("SELECT COUNT(*) FROM saved_articles")
    fun count(): Flow<Int>

    @Query("SELECT * FROM saved_articles WHERE title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%' ORDER BY savedAt DESC")
    fun search(q: String): Flow<List<Article>>
}

@Database(entities = [Article::class], version = 1, exportSchema = false)
abstract class NewsDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
}
