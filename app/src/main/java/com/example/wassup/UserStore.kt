
package com.example.wassup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

class UserStore(context: Context) {

    private val appContext = context.applicationContext

    private val preferences = appContext.getSharedPreferences(
        "wassup_accounts",
        Context.MODE_PRIVATE
    )

    fun loadUsers(): Map<String, UserProfileData> {
        val result = mutableMapOf<String, UserProfileData>()
        val saved = preferences.getString("profiles", null)

        if (!saved.isNullOrEmpty()) {
            try {
                val root = JSONObject(saved)
                val keys = root.keys()

                while (keys.hasNext()) {
                    val email = keys.next()
                    val profile = root.getJSONObject(email)

                    result[email] = UserProfileData(
                        email = email,
                        name = profile.optString(
                            "name",
                            email.substringBefore("@")
                        ),
                        friends = profile.stringList("friends"),
                        pendingRequests = profile.stringList("pendingRequests"),
                        sentRequests = profile.stringList("sentRequests"),
                        acceptedNotifications = profile.stringList(
                            "acceptedNotifications"
                        ),
                        joinedCommunities = profile.stringList(
                            "joinedCommunities"
                        )
                    )
                }
            } catch (_: Exception) {
            }
        }

        if (!result.containsKey("fulano@email.com")) {
            result["fulano@email.com"] = UserProfileData(
                email = "fulano@email.com",
                name = "Fulano Silva",
                joinedCommunities = listOf(
                    "One Piece BR",
                    "Eu Odeio Manga",
                    "Queria Ser Herdeiro"
                )
            )
        }

        return result
    }

    fun saveUsers(users: Map<String, UserProfileData>) {
        val root = JSONObject()

        users.forEach { (email, profile) ->
            root.put(email, JSONObject().apply {
                put("name", profile.name)
                put("friends", JSONArray(profile.friends))
                put("pendingRequests", JSONArray(profile.pendingRequests))
                put("sentRequests", JSONArray(profile.sentRequests))
                put(
                    "acceptedNotifications",
                    JSONArray(profile.acceptedNotifications)
                )
                put(
                    "joinedCommunities",
                    JSONArray(profile.joinedCommunities.distinct())
                )
            })
        }

        preferences.edit()
            .putString("profiles", root.toString())
            .apply()
    }

    fun registerUser(
        name: String,
        email: String,
        password: String
    ): Boolean {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)
        val normalizedName = name.trim()

        if (
            normalizedName.isBlank() ||
            normalizedEmail.isBlank() ||
            password.length < 4
        ) {
            return false
        }

        val users = loadUsers()

        if (normalizedEmail in users) {
            return false
        }

        if (!savePassword(normalizedEmail, password)) {
            return false
        }

        val newUser = UserProfileData(
            email = normalizedEmail,
            name = normalizedName
        )

        saveUsers(
            users + (normalizedEmail to newUser)
        )

        return true
    }

    fun authenticate(
        email: String,
        password: String
    ): Boolean {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)

        if (normalizedEmail !in loadUsers()) {
            return false
        }

        val storedSalt = preferences.getString(
            passwordSaltKey(normalizedEmail),
            null
        )

        val storedHash = preferences.getString(
            passwordHashKey(normalizedEmail),
            null
        )

        if (storedSalt == null && storedHash == null) {
            if (
                normalizedEmail == "fulano@email.com" &&
                password == "123456"
            ) {
                return savePassword(normalizedEmail, password)
            }

            return false
        }

        if (storedSalt == null || storedHash == null) {
            return false
        }

        val providedHash = hashPassword(password, storedSalt)

        return MessageDigest.isEqual(
            storedHash.toByteArray(Charsets.UTF_8),
            providedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun updateProfile(
        email: String,
        newName: String,
        newBio: String
    ): Boolean {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)
        val normalizedName = newName.trim()

        if (normalizedName.isBlank()) {
            return false
        }

        val users = loadUsers()
        val currentUser = users[normalizedEmail] ?: return false

        saveUsers(
            users + (
                    normalizedEmail to currentUser.copy(
                        name = normalizedName
                    )
                    )
        )

        saveBio(normalizedEmail, newBio.trim())

        return true
    }

    fun loadBio(email: String): String {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)

        return preferences.getString(
            "profile_bio_$normalizedEmail",
            ""
        ).orEmpty()
    }

    fun saveBio(email: String, bio: String) {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)

        preferences.edit()
            .putString("profile_bio_$normalizedEmail", bio)
            .apply()
    }

    fun loadLocation(email: String): String {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)

        return preferences.getString(
            "profile_location_$normalizedEmail",
            ""
        ).orEmpty()
    }

    fun saveLocation(
        email: String,
        city: String,
        state: String
    ): Boolean {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)
        val normalizedCity = city.trim()
        val normalizedState = state.trim()

        if (
            normalizedEmail.isBlank() ||
            normalizedCity.isBlank() ||
            normalizedState.isBlank()
        ) {
            return false
        }

        val location = "$normalizedCity - $normalizedState"

        return preferences.edit()
            .putString("profile_location_$normalizedEmail", location)
            .commit()
    }

    fun saveProfilePhoto(
        email: String,
        image: Bitmap
    ): Boolean {
        if (email.isBlank()) return false

        val maxSide = maxOf(image.width, image.height)

        if (maxSide <= 0) return false

        val bitmap = if (maxSide > 512) {
            val scale = 512f / maxSide

            Bitmap.createScaledBitmap(
                image,
                maxOf(1, (image.width * scale).toInt()),
                maxOf(1, (image.height * scale).toInt()),
                true
            )
        } else {
            image
        }

        val fileName = "wassup_profile_${UUID.randomUUID()}.jpg"

        val saved = try {
            appContext.openFileOutput(
                fileName,
                Context.MODE_PRIVATE
            ).use { output ->
                bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    85,
                    output
                )
            }
        } catch (_: Exception) {
            false
        }

        if (!saved) {
            appContext.deleteFile(fileName)
            return false
        }

        val key = photoKey(email)
        val previousFile = preferences.getString(key, null)

        val updated = preferences.edit()
            .putString(key, fileName)
            .commit()

        if (!updated) {
            appContext.deleteFile(fileName)
            return false
        }

        if (previousFile != null && previousFile != fileName) {
            appContext.deleteFile(previousFile)
        }

        return true
    }

    fun loadProfilePhoto(email: String): Bitmap? {
        if (email.isBlank()) return null

        val fileName = preferences.getString(
            photoKey(email),
            null
        ) ?: return null

        return try {
            appContext.openFileInput(fileName).use { input ->
                BitmapFactory.decodeStream(input)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun savePassword(
        email: String,
        password: String
    ): Boolean {
        val salt = UUID.randomUUID().toString()
        val hash = hashPassword(password, salt)

        return preferences.edit()
            .putString(passwordSaltKey(email), salt)
            .putString(passwordHashKey(email), hash)
            .commit()
    }

    private fun hashPassword(
        password: String,
        salt: String
    ): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(
                "$salt:$password".toByteArray(Charsets.UTF_8)
            )

        return Base64.encodeToString(
            bytes,
            Base64.NO_WRAP
        )
    }

    private fun passwordSaltKey(email: String): String {
        return "password_salt_$email"
    }

    private fun passwordHashKey(email: String): String {
        return "password_hash_$email"
    }

    private fun photoKey(email: String): String {
        return "profile_photo_${email.trim().lowercase(Locale.ROOT)}"
    }
}
private fun JSONObject.stringList(key: String): List<String> {
    val array = optJSONArray(key) ?: return emptyList()

    return (0 until array.length()).mapNotNull { index ->
        array.optString(index).takeIf { it.isNotBlank() }
    }
}
