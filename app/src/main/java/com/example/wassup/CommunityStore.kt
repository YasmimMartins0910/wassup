package com.example.wassup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CommunityInfo(
    val name: String,
    val description: String,
    val creatorEmail: String
)

data class TopicPost(
    val id: String,
    val communityName: String,
    val title: String,
    val content: String,
    val authorEmail: String,
    val createdAt: Long,
    val editedAt: Long? = null,
    val comments: List<TopicComment> = emptyList()
)

data class TopicComment(
    val id: String,
    val authorEmail: String,
    val content: String,
    val createdAt: Long,
    val editedAt: Long? = null,
    val deleted: Boolean = false
)

class CommunityStore(private val context: Context) {

    private val preferences = context.getSharedPreferences(
        "wassup_communities",
        Context.MODE_PRIVATE
    )

    private fun readJson(key: String): JSONObject {
        return try {
            JSONObject(preferences.getString(key, null) ?: "{}")
        } catch (_: Exception) {
            JSONObject()
        }
    }

    fun loadCommunityImages(): Map<String, Bitmap?> {
        val json = readJson("communities")
        val communities = mutableMapOf<String, Bitmap?>()
        val names = json.keys()

        while (names.hasNext()) {
            val name = names.next()
            val fileName = json.optString(name)

            val bitmap = if (fileName.isNotBlank()) {
                BitmapFactory.decodeFile(
                    context.getFileStreamPath(fileName).absolutePath
                )
            } else {
                null
            }

            communities[name] = bitmap
        }

        return communities
    }

    fun loadCommunityInfo(): Map<String, CommunityInfo> {
        val metadata = readJson("community_metadata")
        val images = readJson("communities")
        val result = mutableMapOf<String, CommunityInfo>()

        val names = mutableSetOf<String>()

        val imageKeys = images.keys()
        while (imageKeys.hasNext()) {
            names.add(imageKeys.next())
        }

        val metadataKeys = metadata.keys()
        while (metadataKeys.hasNext()) {
            names.add(metadataKeys.next())
        }

        names.forEach { name ->
            val item = metadata.optJSONObject(name)

            result[name] = CommunityInfo(
                name = name,
                description = item?.optString("description").orEmpty(),
                creatorEmail = item?.optString("creatorEmail").orEmpty()
            )
        }

        return result
    }

    fun saveCommunity(
        name: String,
        image: Bitmap?,
        description: String = "",
        creatorEmail: String = ""
    ): Boolean {
        val normalizedName = name.trim()

        if (normalizedName.isBlank()) return false

        val reservedNames = listOf(
            "Wassup",
            "FAQ",
            "One Piece BR",
            "Eu Odeio Manga",
            "Queria Ser Herdeiro"
        )

        val existingNames = loadCommunityInfo().keys + reservedNames

        if (existingNames.any {
                it.equals(normalizedName, ignoreCase = true)
            }) {
            return false
        }

        val fileName = if (image != null) {
            writeImage(image) ?: return false
        } else {
            ""
        }

        val communities = readJson("communities")
        val metadata = readJson("community_metadata")

        communities.put(normalizedName, fileName)

        metadata.put(
            normalizedName,
            JSONObject().apply {
                put("description", description.trim())
                put("creatorEmail", creatorEmail.trim().lowercase())
            }
        )

        val saved = preferences.edit()
            .putString("communities", communities.toString())
            .putString("community_metadata", metadata.toString())
            .commit()

        if (!saved && fileName.isNotBlank()) {
            context.deleteFile(fileName)
        }

        return saved
    }

    fun updateCommunityPhoto(
        name: String,
        userEmail: String,
        image: Bitmap
    ): Boolean {
        val community = loadCommunityInfo()[name] ?: return false

        if (
            community.creatorEmail.isBlank() ||
            !community.creatorEmail.equals(
                userEmail.trim(),
                ignoreCase = true
            )
        ) {
            return false
        }

        val fileName = writeImage(image) ?: return false
        val communities = readJson("communities")
        val previousFile = communities.optString(name)

        communities.put(name, fileName)

        val saved = preferences.edit()
            .putString("communities", communities.toString())
            .commit()

        if (saved) {
            if (previousFile.isNotBlank()) {
                context.deleteFile(previousFile)
            }
        } else {
            context.deleteFile(fileName)
        }

        return saved
    }

    fun updateCommunityDescription(
        name: String,
        userEmail: String,
        description: String
    ): Boolean {
        val metadata = readJson("community_metadata")
        val current = metadata.optJSONObject(name) ?: JSONObject()

        val creatorEmail = current.optString("creatorEmail")

        if (
            creatorEmail.isBlank() ||
            !creatorEmail.equals(
                userEmail.trim(),
                ignoreCase = true
            )
        ) {
            return false
        }

        current.put("description", description.trim())
        current.put("creatorEmail", creatorEmail)

        metadata.put(name, current)

        return preferences.edit()
            .putString("community_metadata", metadata.toString())
            .commit()
    }

    private fun writeImage(image: Bitmap): String? {
        val fileName = "community_${UUID.randomUUID()}.jpg"

        val saved = try {
            context.openFileOutput(
                fileName,
                Context.MODE_PRIVATE
            ).use { output ->
                image.compress(
                    Bitmap.CompressFormat.JPEG,
                    85,
                    output
                )
            }
        } catch (_: Exception) {
            false
        }

        if (!saved) {
            context.deleteFile(fileName)
            return null
        }

        return fileName
    }

    fun loadTopics(): Map<String, List<Pair<String, String>>> {
        val saved = preferences.getString("topics", null)

        if (saved == null) {
            return mapOf(
                "One Piece BR" to listOf(
                    "Teoria do One Piece" to "Onde está o OP"
                ),
                "Eu Odeio Manga" to listOf(
                    "Sabor artificial" to
                            "Ninguém merece suco de manga quente."
                ),
                "Queria Ser Herdeiro" to listOf(
                    "Trabalhar para quê?" to
                            "Acordar cedo devia ser crime."
                )
            )
        }

        return try {
            val json = JSONObject(saved)
            val topics = mutableMapOf<String, List<Pair<String, String>>>()
            val names = json.keys()

            while (names.hasNext()) {
                val name = names.next()
                val array = json.optJSONArray(name) ?: JSONArray()
                val items = mutableListOf<Pair<String, String>>()

                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index)

                    if (item != null) {
                        items.add(
                            item.optString("title") to
                                    item.optString("content")
                        )
                    }
                }

                topics[name] = items
            }

            topics
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveTopics(
        topics: Map<String, List<Pair<String, String>>>
    ) {
        val json = JSONObject()

        topics.forEach { (community, items) ->
            val array = JSONArray()

            items.forEach { (title, content) ->
                array.put(
                    JSONObject().apply {
                        put("title", title)
                        put("content", content)
                    }
                )
            }

            json.put(community, array)
        }

        preferences.edit()
            .putString("topics", json.toString())
            .apply()
    }

    fun loadTopicPosts(): List<TopicPost> {
        val saved = preferences.getString("topic_posts_v2", null)

        if (saved == null) {
            val posts = loadTopics().flatMap { (community, topics) ->
                topics.map { (title, content) ->
                    val sampleByFulano =
                        (community == "One Piece BR" &&
                                title == "Teoria do One Piece" &&
                                content == "Onde está o OP") ||
                                (community == "Eu Odeio Manga" &&
                                        title == "Sabor artificial" &&
                                        content == "Ninguém merece suco de manga quente.") ||
                                (community == "Queria Ser Herdeiro" &&
                                        title == "Trabalhar para quê?" &&
                                        content == "Acordar cedo devia ser crime.")

                    TopicPost(
                        id = UUID.randomUUID().toString(),
                        communityName = community,
                        title = title,
                        content = content,
                        authorEmail = if (sampleByFulano) {
                            "fulano@email.com"
                        } else {
                            ""
                        },
                        createdAt = 0L
                    )
                }
            }

            saveTopicPosts(posts)
            return posts
        }

        return try {
            val array = JSONArray(saved)

            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val replies = item.optJSONArray("comments") ?: JSONArray()

                val comments = (0 until replies.length()).map { replyIndex ->
                    val reply = replies.getJSONObject(replyIndex)

                    TopicComment(
                        id = reply.getString("id"),
                        authorEmail = reply.optString("authorEmail"),
                        content = reply.optString("content"),
                        createdAt = reply.optLong("createdAt"),
                        editedAt = reply.optLong("editedAt")
                            .takeIf { it > 0L },
                        deleted = reply.optBoolean("deleted")
                    )
                }

                TopicPost(
                    id = item.getString("id"),
                    communityName = item.optString("communityName"),
                    title = item.optString("title"),
                    content = item.optString("content"),
                    authorEmail = item.optString("authorEmail"),
                    createdAt = item.optLong("createdAt"),
                    editedAt = item.optLong("editedAt")
                        .takeIf { it > 0L },
                    comments = comments
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun createTopic(
        communityName: String,
        title: String,
        content: String,
        authorEmail: String
    ): Boolean {
        if (
            communityName.isBlank() ||
            title.isBlank() ||
            content.isBlank() ||
            authorEmail.isBlank()
        ) return false

        val post = TopicPost(
            id = UUID.randomUUID().toString(),
            communityName = communityName,
            title = title.trim(),
            content = content.trim(),
            authorEmail = authorEmail,
            createdAt = System.currentTimeMillis()
        )

        saveTopicPosts(loadTopicPosts() + post)
        return true
    }

    fun editTopic(
        topicId: String,
        authorEmail: String,
        title: String,
        content: String
    ): Boolean {
        val posts = loadTopicPosts()
        val current = posts.find { it.id == topicId } ?: return false

        if (
            current.authorEmail != authorEmail ||
            title.isBlank() ||
            content.isBlank()
        ) return false

        saveTopicPosts(posts.map { post ->
            if (post.id == topicId) {
                post.copy(
                    title = title.trim(),
                    content = content.trim(),
                    editedAt = System.currentTimeMillis()
                )
            } else {
                post
            }
        })

        return true
    }

    fun deleteTopic(
        topicId: String,
        authorEmail: String
    ): Boolean {
        val posts = loadTopicPosts()
        val current = posts.find { it.id == topicId } ?: return false

        if (current.authorEmail != authorEmail) return false

        saveTopicPosts(posts.filterNot { it.id == topicId })
        return true
    }

    fun addComment(
        topicId: String,
        authorEmail: String,
        content: String
    ): Boolean {
        val posts = loadTopicPosts()

        if (
            posts.none { it.id == topicId } ||
            authorEmail.isBlank() ||
            content.isBlank()
        ) return false

        val comment = TopicComment(
            id = UUID.randomUUID().toString(),
            authorEmail = authorEmail,
            content = content.trim(),
            createdAt = System.currentTimeMillis()
        )

        saveTopicPosts(posts.map { post ->
            if (post.id == topicId) {
                post.copy(comments = post.comments + comment)
            } else {
                post
            }
        })

        return true
    }

    fun editComment(
        topicId: String,
        commentId: String,
        authorEmail: String,
        content: String
    ): Boolean {
        val posts = loadTopicPosts()
        val topic = posts.find { it.id == topicId } ?: return false
        val comment = topic.comments.find { it.id == commentId }
            ?: return false

        if (
            comment.authorEmail != authorEmail ||
            comment.deleted ||
            content.isBlank()
        ) return false

        saveTopicPosts(posts.map { post ->
            if (post.id == topicId) {
                post.copy(
                    comments = post.comments.map { reply ->
                        if (reply.id == commentId) {
                            reply.copy(
                                content = content.trim(),
                                editedAt = System.currentTimeMillis()
                            )
                        } else {
                            reply
                        }
                    }
                )
            } else {
                post
            }
        })

        return true
    }

    fun deleteComment(
        topicId: String,
        commentId: String,
        authorEmail: String
    ): Boolean {
        val posts = loadTopicPosts()
        val topic = posts.find { it.id == topicId } ?: return false
        val comment = topic.comments.find { it.id == commentId }
            ?: return false

        if (
            comment.authorEmail != authorEmail ||
            comment.deleted
        ) return false

        saveTopicPosts(posts.map { post ->
            if (post.id == topicId) {
                post.copy(
                    comments = post.comments.map { reply ->
                        if (reply.id == commentId) {
                            reply.copy(
                                content = "",
                                editedAt = null,
                                deleted = true
                            )
                        } else {
                            reply
                        }
                    }
                )
            } else {
                post
            }
        })

        return true
    }

    private fun saveTopicPosts(posts: List<TopicPost>) {
        val array = JSONArray()

        posts.forEach { post ->
            val replies = JSONArray()

            post.comments.forEach { reply ->
                replies.put(JSONObject().apply {
                    put("id", reply.id)
                    put("authorEmail", reply.authorEmail)
                    put("content", reply.content)
                    put("createdAt", reply.createdAt)
                    put("editedAt", reply.editedAt)
                    put("deleted", reply.deleted)
                })
            }

            array.put(JSONObject().apply {
                put("id", post.id)
                put("communityName", post.communityName)
                put("title", post.title)
                put("content", post.content)
                put("authorEmail", post.authorEmail)
                put("createdAt", post.createdAt)
                put("editedAt", post.editedAt)
                put("comments", replies)
            })
        }

        preferences.edit()
            .putString("topic_posts_v2", array.toString())
            .apply()
    }
}