package com.example.joyit.core.navigation

object JoyRoutes {
    const val FOLDER_ARG = "bucketId"
    const val FOLDER = "folder/{$FOLDER_ARG}"

    fun folder(bucketId: Long) = "folder/$bucketId"

    const val PLAYER_ARG = "videoId"
    const val PLAYER = "player/{$PLAYER_ARG}"

    fun player(videoId: Long) = "player/$videoId"

    const val AUDIO_ALBUM_ARG = "albumId"
    const val AUDIO_ALBUM = "audio_album/{$AUDIO_ALBUM_ARG}"

    fun audioAlbum(albumId: Long) = "audio_album/$albumId"

    const val NOW_PLAYING = "now_playing"
    const val RECYCLE_BIN = "recycle_bin"
}