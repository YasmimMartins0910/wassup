
package com.example.wassup

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class UserProfileData(
    val email: String,
    val name: String,
    val friends: List<String> = emptyList(),
    val pendingRequests: List<String> = emptyList(),
    val sentRequests: List<String> = emptyList(),
    val acceptedNotifications: List<String> = emptyList(),
    val joinedCommunities: List<String> = emptyList()
)

fun friendEntries(
    emails: List<String>,
    users: Map<String, UserProfileData>
): List<FriendEntry> {
    return emails.distinct().mapNotNull { email ->
        users[email]?.let {
            FriendEntry(
                email = it.email,
                name = it.name
            )
        }
    }
}

fun sendFriendRequest(
    users: Map<String, UserProfileData>,
    requesterEmail: String,
    recipientEmail: String
): Map<String, UserProfileData> {
    if (requesterEmail == recipientEmail) return users

    val requester = users[requesterEmail] ?: return users
    val recipient = users[recipientEmail] ?: return users

    if (
        recipientEmail in requester.friends ||
        requesterEmail in recipient.friends ||
        requesterEmail in recipient.pendingRequests ||
        recipientEmail in requester.pendingRequests
    ) {
        return users
    }

    return users + mapOf(
        requesterEmail to requester.copy(
            sentRequests = (
                    requester.sentRequests + recipientEmail
                    ).distinct()
        ),
        recipientEmail to recipient.copy(
            pendingRequests = (
                    recipient.pendingRequests + requesterEmail
                    ).distinct()
        )
    )
}

fun acceptFriendRequest(
    users: Map<String, UserProfileData>,
    recipientEmail: String,
    requesterEmail: String
): Map<String, UserProfileData> {
    val recipient = users[recipientEmail] ?: return users
    val requester = users[requesterEmail] ?: return users

    if (
        requesterEmail !in recipient.pendingRequests ||
        recipientEmail == requesterEmail
    ) {
        return users
    }

    return users + mapOf(
        recipientEmail to recipient.copy(
            friends = (
                    recipient.friends + requesterEmail
                    ).distinct(),
            pendingRequests =
                recipient.pendingRequests - requesterEmail,
            sentRequests =
                recipient.sentRequests - requesterEmail
        ),
        requesterEmail to requester.copy(
            friends = (
                    requester.friends + recipientEmail
                    ).distinct(),
            sentRequests =
                requester.sentRequests - recipientEmail,
            pendingRequests =
                requester.pendingRequests - recipientEmail,
            acceptedNotifications = (
                    requester.acceptedNotifications + recipientEmail
                    ).distinct()
        )
    )
}

fun dismissFriendNotification(
    users: Map<String, UserProfileData>,
    currentEmail: String,
    acceptedByEmail: String
): Map<String, UserProfileData> {
    val current = users[currentEmail] ?: return users

    return users + (
            currentEmail to current.copy(
                acceptedNotifications =
                    current.acceptedNotifications - acceptedByEmail
            )
            )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    val navBackStackEntry by
    navController.currentBackStackEntryAsState()

    val currentRoute = navBackStackEntry?.destination?.route

    val context = LocalContext.current

    val userStore = remember(context) {
        UserStore(context.applicationContext)
    }

    val communityStore = remember(context) {
        CommunityStore(context.applicationContext)
    }

    val topicDao = remember(context) {
        TopicDatabase
            .getDatabase(context.applicationContext)
            .topicDao()
    }

    val commentDao = remember(context) {
        TopicDatabase
            .getDatabase(context.applicationContext)
            .commentDao()
    }

    val topicScope = rememberCoroutineScope()

    val fulanoCommunities = listOf(
        "One Piece BR",
        "Eu Odeio Manga",
        "Queria Ser Herdeiro"
    )

    val defaultCommunities = listOf(
        "Wassup",
        "FAQ"
    )

    var usersDb by remember(userStore) {
        val storedUsers = userStore.loadUsers()
        val fulano = storedUsers["fulano@email.com"]

        val initialUsers = if (
            fulano != null &&
            fulano.joinedCommunities.isEmpty()
        ) {
            storedUsers + (
                    "fulano@email.com" to fulano.copy(
                        joinedCommunities = fulanoCommunities
                    )
                    )
        } else {
            storedUsers
        }

        if (initialUsers != storedUsers) {
            userStore.saveUsers(initialUsers)
        }

        mutableStateOf(initialUsers)
    }

    val roomTopics by remember(topicDao) {
        topicDao.listAll()
    }.collectAsState(initial = emptyList())

    val commentCounts by remember(commentDao) {
        commentDao.countByTopic()
    }.collectAsState(initial = emptyList())

    LaunchedEffect(topicDao, commentDao) {
        val preferences = context.getSharedPreferences(
            "wassup_room_migration",
            android.content.Context.MODE_PRIVATE
        )

        if (!preferences.getBoolean("topics_imported", false)) {
            val oldTopics = communityStore.loadTopicPosts()

            oldTopics.forEach { topic ->
                topicDao.insert(topic.toTopicEntity())

                topic.comments.forEach { comment ->
                    commentDao.insert(
                        comment.toCommentEntity(topic.id)
                    )
                }
            }

            preferences.edit()
                .putBoolean("topics_imported", true)
                .commit()
        }
    }

    var communityImages by remember(communityStore) {
        mutableStateOf(
            communityStore.loadCommunityImages()
        )
    }

    var communityInfo by remember(communityStore) {
        mutableStateOf(
            communityStore.loadCommunityInfo()
        )
    }

    var loggedUserEmail by rememberSaveable {
        mutableStateOf("")
    }

    var loginError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var profileRevision by rememberSaveable {
        mutableIntStateOf(0)
    }

    var isSearchingUser by rememberSaveable {
        mutableStateOf(false)
    }

    var userSearchQuery by rememberSaveable {
        mutableStateOf("")
    }

    val selectedSortOrder by remember(context) {
        UserPreferences.readSortPreference(
            context.applicationContext
        )
    }.collectAsState(initial = null)

    val loggedUserName =
        usersDb[loggedUserEmail]?.name ?: "Novo Usuário"

    val availableCommunities = (
            defaultCommunities +
                    fulanoCommunities +
                    communityImages.keys.toList() +
                    communityInfo.keys.toList()
            ).distinct()

    val createdCommunities = communityInfo.values
        .filter {
            loggedUserEmail.isNotBlank() &&
                    it.creatorEmail.equals(
                        loggedUserEmail,
                        ignoreCase = true
                    )
        }
        .map {
            it.name
        }
        .distinct()

    val showBars =
        currentRoute != null && currentRoute != "login"

    val filteredUsers = usersDb.values
        .filter {
            it.email != loggedUserEmail &&
                    (
                            it.name.contains(
                                userSearchQuery.trim(),
                                ignoreCase = true
                            ) ||
                                    it.email.contains(
                                        userSearchQuery.trim(),
                                        ignoreCase = true
                                    )
                            )
        }
        .sortedBy {
            it.name
        }

    fun updateUsers(updated: Map<String, UserProfileData>) {
        if (updated != usersDb) {
            usersDb = updated
            userStore.saveUsers(updated)
        }
    }

    fun refreshCommunities() {
        communityImages = communityStore.loadCommunityImages()
        communityInfo = communityStore.loadCommunityInfo()
    }

    fun isCommunityMember(
        communityName: String,
        email: String
    ): Boolean {
        if (email.isBlank()) return false

        if (communityName in defaultCommunities) {
            return true
        }

        return communityName in usersDb[email]
            ?.joinedCommunities
            .orEmpty()
    }

    fun joinCommunity(name: String) {
        val user = usersDb[loggedUserEmail] ?: return

        if (name !in availableCommunities) return
        if (name in defaultCommunities) return
        if (name in user.joinedCommunities) return

        updateUsers(
            usersDb + (
                    loggedUserEmail to user.copy(
                        joinedCommunities = (
                                user.joinedCommunities + name
                                ).distinct()
                    )
                    )
        )
    }

    fun openUserProfile(email: String) {
        navController.navigate(
            "userProfile/${Uri.encode(email)}"
        )
    }

    fun openCommunity(name: String) {
        navController.navigate(
            "community/${Uri.encode(name)}"
        )
    }

    fun openTopic(topicId: String) {
        navController.navigate(
            "topicdetail/${Uri.encode(topicId)}"
        )
    }

    fun enterAccount(email: String) {
        usersDb = userStore.loadUsers()
        loggedUserEmail = email
        loginError = null
        isSearchingUser = false
        userSearchQuery = ""

        navController.navigate("profile") {
            popUpTo("login") {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    Scaffold(
        topBar = {
            if (showBars) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TopAppBar(
                        title = {
                            if (isSearchingUser) {
                                OutlinedTextField(
                                    value = userSearchQuery,
                                    onValueChange = {
                                        userSearchQuery = it
                                    },
                                    placeholder = {
                                        Text(
                                            "Buscar usuário...",
                                            fontSize = 14.sp
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(0.9f),
                                    colors =
                                        OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor =
                                                MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor =
                                                MaterialTheme.colorScheme.surface
                                        )
                                )
                            } else {
                                Text(
                                    text = "Wassup",
                                    fontFamily = FontFamily(
                                        Font(
                                            R.font.fredoka_bold,
                                            weight = FontWeight.Bold
                                        )
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    isSearchingUser = !isSearchingUser

                                    if (!isSearchingUser) {
                                        userSearchQuery = ""
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSearchingUser) {
                                        Icons.Default.Close
                                    } else {
                                        Icons.Default.PersonAdd
                                    },
                                    contentDescription = "Buscar Usuário",
                                    tint =
                                        MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        },
                        colors =
                            TopAppBarDefaults.topAppBarColors(
                                containerColor =
                                    MaterialTheme.colorScheme.primary,
                                titleContentColor =
                                    MaterialTheme.colorScheme.onPrimary
                            )
                    )

                    if (
                        isSearchingUser &&
                        userSearchQuery.isNotBlank()
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 4.dp
                                ),
                            shadowElevation = 8.dp,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .padding(8.dp)
                            ) {
                                items(
                                    items = filteredUsers,
                                    key = { it.email }
                                ) { user ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clickable {
                                                isSearchingUser = false
                                                userSearchQuery = ""
                                                openUserProfile(user.email)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment =
                                                Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector =
                                                    Icons.Default.Person,
                                                contentDescription = null,
                                                modifier = Modifier.padding(
                                                    end = 12.dp
                                                )
                                            )

                                            Text(
                                                text = user.name,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (showBars) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == "profile",
                        onClick = {
                            navController.navigate("profile") {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = "Perfil"
                            )
                        },
                        label = {
                            Text("Meu Perfil")
                        }
                    )

                    NavigationBarItem(
                        selected = currentRoute == "createCommunity",
                        onClick = {
                            navController.navigate("createCommunity") {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = "Comunidades"
                            )
                        },
                        label = {
                            Text("Comunidades")
                        }
                    )

                    NavigationBarItem(
                        selected = currentRoute == "friendsList",
                        onClick = {
                            navController.navigate("friendsList") {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                Icons.Default.Group,
                                contentDescription = "Amigos"
                            )
                        },
                        label = {
                            Text("Amigos")
                        }
                    )

                    NavigationBarItem(
                        selected = currentRoute == "settings",
                        onClick = {
                            navController.navigate("settings") {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Configurações"
                            )
                        },
                        label = {
                            Text("Ajustes")
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "login",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("login") {
                LoginScreen(
                    onLogin = { email, password ->
                        val normalizedEmail = email
                            .trim()
                            .lowercase(Locale.ROOT)

                        if (
                            userStore.authenticate(
                                normalizedEmail,
                                password
                            )
                        ) {
                            enterAccount(normalizedEmail)
                        } else {
                            loginError =
                                "E-mail ou senha incorretos."
                        }
                    },
                    onRegister = { name, email, password ->
                        val normalizedEmail = email
                            .trim()
                            .lowercase(Locale.ROOT)

                        if (
                            normalizedEmail in userStore.loadUsers()
                        ) {
                            loginError =
                                "Este e-mail já está cadastrado."
                        } else {
                            val registered =
                                userStore.registerUser(
                                    name = name,
                                    email = normalizedEmail,
                                    password = password
                                )

                            if (registered) {
                                enterAccount(normalizedEmail)
                            } else {
                                loginError =
                                    "Não foi possível criar a conta."
                            }
                        }
                    },
                    errorMessage = loginError,
                    onClearError = {
                        loginError = null
                    }
                )
            }

            composable("profile") {
                val currentUserData = usersDb[loggedUserEmail]

                val myCommunities = (
                        defaultCommunities +
                                currentUserData?.joinedCommunities.orEmpty()
                        ).distinct()

                val currentPhoto = remember(
                    loggedUserEmail,
                    profileRevision
                ) {
                    userStore.loadProfilePhoto(
                        loggedUserEmail
                    )
                }

                val currentBio = remember(
                    loggedUserEmail,
                    profileRevision
                ) {
                    userStore.loadBio(loggedUserEmail)
                }

                val currentLocation = remember(
                    loggedUserEmail,
                    profileRevision
                ) {
                    userStore.loadLocation(loggedUserEmail)
                }

                ProfileScreen(
                    userName = loggedUserName,
                    isOwnProfile = true,
                    joinedCommunities = myCommunities,
                    profilePhoto = currentPhoto,
                    profileBio = currentBio,
                    profileLocation = currentLocation,
                    onSaveLocation = { city, state ->
                        if (
                            userStore.saveLocation(
                                loggedUserEmail,
                                city,
                                state
                            )
                        ) {
                            profileRevision++
                        }
                    },
                    onSaveProfile = { newName, newBio ->
                        val updated =
                            userStore.updateProfile(
                                email = loggedUserEmail,
                                newName = newName,
                                newBio = newBio
                            )

                        if (updated) {
                            usersDb = userStore.loadUsers()
                            profileRevision++
                        }
                    },
                    onProfilePhotoSelected = { bitmap ->
                        val saved =
                            userStore.saveProfilePhoto(
                                loggedUserEmail,
                                bitmap
                            )

                        if (saved) {
                            profileRevision++
                        }
                    },
                    pendingRequests = friendEntries(
                        currentUserData?.pendingRequests.orEmpty(),
                        usersDb
                    ),
                    friends = friendEntries(
                        currentUserData?.friends.orEmpty(),
                        usersDb
                    ),
                    acceptedNotifications = friendEntries(
                        currentUserData?.acceptedNotifications.orEmpty(),
                        usersDb
                    ),
                    onAcceptRequest = { requesterEmail ->
                        updateUsers(
                            acceptFriendRequest(
                                usersDb,
                                loggedUserEmail,
                                requesterEmail
                            )
                        )
                    },
                    onDismissNotification = { acceptedByEmail ->
                        updateUsers(
                            dismissFriendNotification(
                                usersDb,
                                loggedUserEmail,
                                acceptedByEmail
                            )
                        )
                    },
                    onCommunityClick = { name ->
                        openCommunity(name)
                    },
                    onGoToCommunitiesClick = {
                        navController.navigate("createCommunity")
                    },
                    onFriendClick = { friendEmail ->
                        openUserProfile(friendEmail)
                    }
                )
            }

            composable(
                route = "userProfile/{targetEmail}",
                arguments = listOf(
                    navArgument("targetEmail") {
                        type = NavType.StringType
                    }
                )
            ) { backStackEntry ->
                val targetEmail = backStackEntry.arguments
                    ?.getString("targetEmail")
                    .orEmpty()

                val targetUserData = usersDb[targetEmail]
                val currentUserData = usersDb[loggedUserEmail]
                val isMe = targetEmail == loggedUserEmail

                val hasSentReq =
                    targetEmail in currentUserData
                        ?.sentRequests.orEmpty() ||
                            loggedUserEmail in targetUserData
                        ?.pendingRequests.orEmpty()

                val hasReceivedReq =
                    targetEmail in currentUserData
                        ?.pendingRequests.orEmpty()

                val isFriend =
                    targetEmail in currentUserData
                        ?.friends.orEmpty() &&
                            loggedUserEmail in targetUserData
                        ?.friends.orEmpty()

                if (targetUserData != null) {
                    val targetCommunities = (
                            defaultCommunities +
                                    targetUserData.joinedCommunities
                            ).distinct()

                    val targetPhoto = remember(
                        targetEmail,
                        profileRevision
                    ) {
                        userStore.loadProfilePhoto(targetEmail)
                    }

                    val targetBio = remember(
                        targetEmail,
                        profileRevision
                    ) {
                        userStore.loadBio(targetEmail)
                    }

                    val targetLocation = remember(
                        targetEmail,
                        profileRevision
                    ) {
                        userStore.loadLocation(targetEmail)
                    }

                    ProfileScreen(
                        userName = targetUserData.name,
                        isOwnProfile = isMe,
                        joinedCommunities = targetCommunities,
                        profilePhoto = targetPhoto,
                        profileBio = targetBio,
                        profileLocation = targetLocation,
                        onSaveLocation = { city, state ->
                            if (
                                isMe &&
                                userStore.saveLocation(
                                    loggedUserEmail,
                                    city,
                                    state
                                )
                            ) {
                                profileRevision++
                            }
                        },
                        onSaveProfile = { newName, newBio ->
                            if (isMe) {
                                val updated =
                                    userStore.updateProfile(
                                        email = loggedUserEmail,
                                        newName = newName,
                                        newBio = newBio
                                    )

                                if (updated) {
                                    usersDb = userStore.loadUsers()
                                    profileRevision++
                                }
                            }
                        },
                        onProfilePhotoSelected = { bitmap ->
                            if (isMe) {
                                val saved =
                                    userStore.saveProfilePhoto(
                                        loggedUserEmail,
                                        bitmap
                                    )

                                if (saved) {
                                    profileRevision++
                                }
                            }
                        },
                        pendingRequests = if (isMe) {
                            friendEntries(
                                targetUserData.pendingRequests,
                                usersDb
                            )
                        } else {
                            emptyList()
                        },
                        friends = friendEntries(
                            targetUserData.friends,
                            usersDb
                        ),
                        acceptedNotifications = if (isMe) {
                            friendEntries(
                                targetUserData.acceptedNotifications,
                                usersDb
                            )
                        } else {
                            emptyList()
                        },
                        hasSentRequest = hasSentReq,
                        hasReceivedRequest = hasReceivedReq,
                        isAlreadyFriends = isFriend,
                        onSendFriendRequest = {
                            updateUsers(
                                sendFriendRequest(
                                    usersDb,
                                    loggedUserEmail,
                                    targetEmail
                                )
                            )
                        },
                        onAcceptRequest = { requesterEmail ->
                            updateUsers(
                                acceptFriendRequest(
                                    usersDb,
                                    loggedUserEmail,
                                    requesterEmail
                                )
                            )
                        },
                        onDismissNotification = { acceptedByEmail ->
                            updateUsers(
                                dismissFriendNotification(
                                    usersDb,
                                    loggedUserEmail,
                                    acceptedByEmail
                                )
                            )
                        },
                        onCommunityClick = { name ->
                            openCommunity(name)
                        },
                        onGoToCommunitiesClick = {
                            navController.navigate("createCommunity")
                        },
                        onFriendClick = { friendEmail ->
                            openUserProfile(friendEmail)
                        }
                    )
                } else {
                    Text(
                        text = "Este perfil não foi encontrado.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            composable("createCommunity") {
                val userCommunities = usersDb[loggedUserEmail]
                    ?.joinedCommunities.orEmpty()

                CreateCommunityScreen(
                    joinedCommunities = (
                            defaultCommunities + userCommunities
                            ).distinct(),
                    createdCommunities = createdCommunities,
                    availableCommunities = availableCommunities,
                    onCommunityClick = { name ->
                        openCommunity(name)
                    },
                    onSaveCommunity = {
                            name: String,
                            description: String,
                            bitmap: Bitmap? ->

                        val saved = communityStore.saveCommunity(
                            name = name,
                            image = bitmap,
                            description = description,
                            creatorEmail = loggedUserEmail
                        )

                        if (saved) {
                            refreshCommunities()

                            val creator = usersDb[loggedUserEmail]

                            if (creator != null) {
                                updateUsers(
                                    usersDb + (
                                            loggedUserEmail to creator.copy(
                                                joinedCommunities = (
                                                        creator.joinedCommunities +
                                                                name
                                                        ).distinct()
                                            )
                                            )
                                )
                            }
                        }

                        saved
                    }
                )
            }

            composable("friendsList") {
                val currentUserData = usersDb[loggedUserEmail]

                FriendsScreen(
                    friends = friendEntries(
                        currentUserData?.friends.orEmpty(),
                        usersDb
                    ),
                    onFriendClick = { friendEmail ->
                        openUserProfile(friendEmail)
                    }
                )
            }

            composable("settings") {
                val scope = rememberCoroutineScope()

                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Configurações",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Ordem dos tópicos",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "Escolha como visualizar os tópicos das comunidades.",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (selectedSortOrder == null) {
                                    CircularProgressIndicator()
                                } else {
                                    val options = listOf(
                                        TopicSortOrder.NEWEST to "Mais recentes primeiro",
                                        TopicSortOrder.OLDEST to "Mais antigos primeiro",
                                        TopicSortOrder.POPULAR to "Mais populares primeiro"
                                    )

                                    options.forEach { (order, label) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    scope.launch {
                                                        UserPreferences.saveSortPreference(
                                                            context.applicationContext,
                                                            order
                                                        )
                                                    }
                                                },
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selectedSortOrder == order,
                                                onClick = null
                                            )

                                            Text(
                                                text = label,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                loggedUserEmail = ""
                                loginError = null
                                isSearchingUser = false
                                userSearchQuery = ""

                                navController.navigate("login") {
                                    popUpTo(navController.graph.id) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp)
                            )

                            Text("Logout")
                        }
                    }
                }
            }

            composable(
                route = "community/{name}",
                arguments = listOf(
                    navArgument("name") {
                        type = NavType.StringType
                    }
                )
            ) { backStackEntry ->
                val name = backStackEntry.arguments
                    ?.getString("name")
                    .orEmpty()

                val communityBitmap = communityImages[name]
                val communityDetails = communityInfo[name]

                val countByTopic = commentCounts.associate {
                    it.topicId to it.commentCount
                }

                val communityPosts = roomTopics
                    .map { it.toTopicPost() }
                    .filter {
                        it.communityName == name
                    }
                    .let { posts ->
                        when (selectedSortOrder) {
                            TopicSortOrder.OLDEST ->
                                posts.sortedBy { it.createdAt }

                            TopicSortOrder.POPULAR ->
                                posts.sortedWith(
                                    compareByDescending<TopicPost> { post ->
                                        countByTopic[post.id] ?: 0
                                    }.thenByDescending { it.createdAt }
                                )

                            else ->
                                posts.sortedByDescending { it.createdAt }
                        }
                    }

                val currentMembership = isCommunityMember(
                    name,
                    loggedUserEmail
                )

                val isCreator =
                    loggedUserEmail.isNotBlank() &&
                            communityDetails
                                ?.creatorEmail
                                ?.equals(
                                    loggedUserEmail,
                                    ignoreCase = true
                                ) == true

                if (selectedSortOrder == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    CommunityDetailScreen(
                        communityName = name,
                        communityDescription =
                            communityDetails?.description.orEmpty(),
                        communityImage = communityBitmap,
                        isCreator = isCreator,
                        topicsList = emptyList(),
                        topicPosts = communityPosts,
                        currentUserEmail = loggedUserEmail,
                        userProfiles = usersDb,
                        isMember = currentMembership,
                        onJoinCommunity = {
                            joinCommunity(name)
                        },
                        onChangeCommunityPhoto = { bitmap ->
                            if (isCreator) {
                                val updated =
                                    communityStore.updateCommunityPhoto(
                                        name = name,
                                        userEmail = loggedUserEmail,
                                        image = bitmap
                                    )

                                if (updated) {
                                    refreshCommunities()
                                }
                            }
                        },
                        onSaveCommunityDescription = { newDescription ->
                            if (isCreator) {
                                val updated =
                                    communityStore.updateCommunityDescription(
                                        name = name,
                                        userEmail = loggedUserEmail,
                                        description = newDescription
                                    )

                                if (updated) {
                                    refreshCommunities()
                                }
                            }
                        },
                        onCreateTopicClick = {
                            if (
                                isCommunityMember(
                                    name,
                                    loggedUserEmail
                                )
                            ) {
                                navController.navigate(
                                    "createtopic/${Uri.encode(name)}"
                                )
                            }
                        },
                        onTopicClick = { _, _ -> },
                        onTopicPostClick = { topicId ->
                            openTopic(topicId)
                        },
                        onUserClick = { authorEmail ->
                            if (authorEmail == loggedUserEmail) {
                                navController.navigate("profile")
                            } else if (
                                usersDb.containsKey(authorEmail)
                            ) {
                                openUserProfile(authorEmail)
                            }
                        },
                        onDeleteTopic = { topicId ->
                            val topicToDelete = roomTopics.firstOrNull {
                                it.topicId == topicId &&
                                        it.authorEmail == loggedUserEmail
                            }

                            if (topicToDelete != null) {
                                topicScope.launch {
                                    topicDao.delete(topicToDelete)
                                }
                            }
                        },
                        onBackClick = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            composable(
                route = "createtopic/{name}",
                arguments = listOf(
                    navArgument("name") {
                        type = NavType.StringType
                    }
                )
            ) { backStackEntry ->
                val name = backStackEntry.arguments
                    ?.getString("name")
                    .orEmpty()

                CreateTopicScreen(
                    communityName = name,
                    onSaveTopic = { newTopicTitle, newTopicContent ->
                        if (
                            isCommunityMember(
                                name,
                                loggedUserEmail
                            ) &&
                            newTopicTitle.isNotBlank() &&
                            newTopicContent.isNotBlank()
                        ) {
                            topicScope.launch {
                                val newTopic = TopicEntity(
                                    topicId = UUID.randomUUID().toString(),
                                    communityName = name,
                                    title = newTopicTitle.trim(),
                                    content = newTopicContent.trim(),
                                    authorEmail = loggedUserEmail
                                )

                                val createdId = topicDao.insert(newTopic)

                                if (createdId != -1L) {
                                    navController.popBackStack()
                                }
                            }
                        }
                    }
                )
            }

            composable(
                route = "topicdetail/{topicId}",
                arguments = listOf(
                    navArgument("topicId") {
                        type = NavType.StringType
                    }
                )
            ) { backStackEntry ->
                val topicId = backStackEntry.arguments
                    ?.getString("topicId")
                    .orEmpty()

                val topicComments by remember(topicId, commentDao) {
                    commentDao.listByTopicId(topicId)
                }.collectAsState(initial = emptyList())

                val topic = roomTopics.firstOrNull {
                    it.topicId == topicId
                }?.toTopicPost(
                    topicComments.map { it.toTopicComment() }
                )

                if (topic != null) {
                    TopicDetailScreen(
                        topicTitle = topic.title,
                        topicContent = topic.content,
                        topicPost = topic,
                        currentUserEmail = loggedUserEmail,
                        userProfiles = usersDb,
                        onUserClick = { authorEmail ->
                            if (authorEmail == loggedUserEmail) {
                                navController.navigate("profile")
                            } else if (
                                usersDb.containsKey(authorEmail)
                            ) {
                                openUserProfile(authorEmail)
                            }
                        },
                        onEditTopic = { id, newTitle, newContent ->
                            val topicToEdit = roomTopics.firstOrNull {
                                it.topicId == id &&
                                        it.authorEmail == loggedUserEmail
                            }

                            if (
                                topicToEdit != null &&
                                newTitle.isNotBlank() &&
                                newContent.isNotBlank()
                            ) {
                                topicScope.launch {
                                    topicDao.update(
                                        topicToEdit.copy(
                                            title = newTitle.trim(),
                                            content = newContent.trim(),
                                            editedAt = System.currentTimeMillis()
                                        )
                                    )
                                }
                            }
                        },
                        onDeleteTopic = { id ->
                            val topicToDelete = roomTopics.firstOrNull {
                                it.topicId == id &&
                                        it.authorEmail == loggedUserEmail
                            }

                            if (topicToDelete != null) {
                                topicScope.launch {
                                    topicDao.delete(topicToDelete)
                                    navController.popBackStack()
                                }
                            }
                        },
                        onAddComment = { id, commentContent ->
                            if (
                                commentContent.isNotBlank() &&
                                loggedUserEmail.isNotBlank() &&
                                isCommunityMember(
                                    topic.communityName,
                                    loggedUserEmail
                                )
                            ) {
                                topicScope.launch {
                                    if (
                                        topicDao.findByTopicId(id).first() != null
                                    ) {
                                        commentDao.insert(
                                            CommentEntity(
                                                id = UUID.randomUUID().toString(),
                                                topicId = id,
                                                authorEmail = loggedUserEmail,
                                                content = commentContent.trim(),
                                                createdAt = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        onEditComment = { _, commentId, newContent ->
                            if (newContent.isNotBlank()) {
                                topicScope.launch {
                                    commentDao.editComment(
                                        id = commentId,
                                        authorEmail = loggedUserEmail,
                                        content = newContent.trim(),
                                        editedAt = System.currentTimeMillis()
                                    )
                                }
                            }
                        },
                        onDeleteComment = { _, commentId ->
                            topicScope.launch {
                                commentDao.deleteComment(
                                    id = commentId,
                                    authorEmail = loggedUserEmail
                                )
                            }
                        },
                        onBackClick = {
                            navController.popBackStack()
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Tópico não encontrado.")

                        OutlinedButton(
                            onClick = {
                                navController.popBackStack()
                            }
                        ) {
                            Text("Voltar")
                        }
                    }
                }
            }
        }
    }
}
