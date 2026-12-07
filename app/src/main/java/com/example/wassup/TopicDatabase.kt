
package com.example.wassup

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey
    val topicId: String,
    val communityName: String,
    val title: String,
    val content: String,
    val authorEmail: String,
    val createdAt: Long = System.currentTimeMillis(),
    val editedAt: Long? = null
)

@Entity(
    tableName = "comments",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["topicId"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["topicId"])]
)
data class CommentEntity(
    @PrimaryKey
    val id: String,
    val topicId: String,
    val authorEmail: String,
    val content: String,
    val createdAt: Long,
    val editedAt: Long? = null,
    val deleted: Boolean = false
)

data class CommentCount(
    val topicId: String,
    val commentCount: Int
)

@Dao
interface TopicDao {

    @Query("SELECT * FROM topics ORDER BY createdAt DESC")
    fun listAll(): Flow<List<TopicEntity>>

    @Query(
        "SELECT * FROM topics WHERE communityName = :communityName ORDER BY createdAt DESC"
    )
    fun listByCommunity(
        communityName: String
    ): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics WHERE topicId = :topicId LIMIT 1")
    fun findByTopicId(
        topicId: String
    ): Flow<TopicEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(topic: TopicEntity): Long

    @Update
    suspend fun update(topic: TopicEntity)

    @Delete
    suspend fun delete(topic: TopicEntity)
}

@Dao
interface CommentDao {

    @Query(
        "SELECT * FROM comments WHERE topicId = :topicId ORDER BY createdAt ASC"
    )
    fun listByTopicId(
        topicId: String
    ): Flow<List<CommentEntity>>

    @Query(
        "SELECT topicId, COUNT(*) AS commentCount FROM comments WHERE deleted = 0 GROUP BY topicId"
    )
    fun countByTopic(): Flow<List<CommentCount>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(comment: CommentEntity): Long

    @Query(
        "UPDATE comments SET content = :content, editedAt = :editedAt WHERE id = :id AND authorEmail = :authorEmail AND deleted = 0"
    )
    suspend fun editComment(
        id: String,
        authorEmail: String,
        content: String,
        editedAt: Long
    ): Int

    @Query(
        "UPDATE comments SET content = '', editedAt = NULL, deleted = 1 WHERE id = :id AND authorEmail = :authorEmail AND deleted = 0"
    )
    suspend fun deleteComment(
        id: String,
        authorEmail: String
    ): Int
}

@Database(
    entities = [TopicEntity::class, CommentEntity::class],
    version = 2,
    exportSchema = false
)
abstract class TopicDatabase : RoomDatabase() {

    abstract fun topicDao(): TopicDao

    abstract fun commentDao(): CommentDao

    companion object {

        @Volatile
        private var instance: TopicDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE `legacy_comments_temp` (
                        `topicId` TEXT NOT NULL,
                        `commentsJson` TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO `legacy_comments_temp` (`topicId`, `commentsJson`)
                    SELECT `topicId`, `commentsJson` FROM `topics`
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE `topics_new` (
                        `topicId` TEXT NOT NULL PRIMARY KEY,
                        `communityName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `authorEmail` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `editedAt` INTEGER
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO `topics_new` (
                        `topicId`,
                        `communityName`,
                        `title`,
                        `content`,
                        `authorEmail`,
                        `createdAt`,
                        `editedAt`
                    )
                    SELECT
                        `topicId`,
                        `communityName`,
                        `title`,
                        `content`,
                        `authorEmail`,
                        `createdAt`,
                        `editedAt`
                    FROM `topics`
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE `topics`")

                db.execSQL(
                    "ALTER TABLE `topics_new` RENAME TO `topics`"
                )

                db.execSQL(
                    """
                    CREATE TABLE `comments` (
                        `id` TEXT NOT NULL,
                        `topicId` TEXT NOT NULL,
                        `authorEmail` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `editedAt` INTEGER,
                        `deleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`topicId`)
                            REFERENCES `topics`(`topicId`)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    "CREATE INDEX `index_comments_topicId` ON `comments` (`topicId`)"
                )

                db.query(
                    "SELECT `topicId`, `commentsJson` FROM `legacy_comments_temp`"
                ).use { cursor ->

                    while (cursor.moveToNext()) {
                        val topicId = cursor.getString(0)
                        val comments = JSONArray(cursor.getString(1))

                        for (index in 0 until comments.length()) {
                            val comment = comments.getJSONObject(index)

                            db.execSQL(
                                """
                                INSERT OR IGNORE INTO `comments` (
                                    `id`,
                                    `topicId`,
                                    `authorEmail`,
                                    `content`,
                                    `createdAt`,
                                    `editedAt`,
                                    `deleted`
                                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                                """.trimIndent(),
                                arrayOf(
                                    comment.getString("id"),
                                    topicId,
                                    comment.optString("authorEmail"),
                                    comment.optString("content"),
                                    comment.optLong("createdAt"),
                                    comment.optLong("editedAt")
                                        .takeIf { it > 0L },
                                    if (comment.optBoolean("deleted")) 1 else 0
                                )
                            )
                        }
                    }
                }

                db.execSQL("DROP TABLE `legacy_comments_temp`")
            }
        }

        fun getDatabase(context: Context): TopicDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TopicDatabase::class.java,
                    "wassup_topics.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also {
                        instance = it
                    }
            }
        }
    }
}

fun TopicPost.toTopicEntity(): TopicEntity {
    return TopicEntity(
        topicId = id,
        communityName = communityName,
        title = title,
        content = content,
        authorEmail = authorEmail,
        createdAt = createdAt,
        editedAt = editedAt
    )
}

fun TopicEntity.toTopicPost(
    comments: List<TopicComment> = emptyList()
): TopicPost {
    return TopicPost(
        id = topicId,
        communityName = communityName,
        title = title,
        content = content,
        authorEmail = authorEmail,
        createdAt = createdAt,
        editedAt = editedAt,
        comments = comments
    )
}

fun TopicComment.toCommentEntity(topicId: String): CommentEntity {
    return CommentEntity(
        id = id,
        topicId = topicId,
        authorEmail = authorEmail,
        content = content,
        createdAt = createdAt,
        editedAt = editedAt,
        deleted = deleted
    )
}

fun CommentEntity.toTopicComment(): TopicComment {
    return TopicComment(
        id = id,
        authorEmail = authorEmail,
        content = content,
        createdAt = createdAt,
        editedAt = editedAt,
        deleted = deleted
    )
}
