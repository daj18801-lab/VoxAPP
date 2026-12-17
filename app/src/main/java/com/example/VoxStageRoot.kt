internal fun resolveFirestoreInstance(context: Context, databaseId: String): FirebaseFirestore {
    runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
    }
    val cleanId = databaseId.trim()
    if (cleanId.isNotEmpty() && !cleanId.equals("(default)", ignoreCase = true) && !cleanId.equals("default", ignoreCase = true)) {
        runCatching { FirebaseFirestore.getInstance(cleanId) }
            .getOrNull()
            ?.let { return it }
    }
    return runCatching { FirebaseFirestore.getInstance() }
        .getOrElse {
            throw IllegalStateException("FirebaseFirestore could not be initialized", it)
        }
}
