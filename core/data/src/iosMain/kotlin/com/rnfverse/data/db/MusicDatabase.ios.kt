package com.rnfverse.data.db

import androidx.room.Room
import androidx.room.RoomDatabase
import com.rnfverse.common.DB_NAME
import com.rnfverse.data.io.appDataDirectory

actual fun getDatabaseBuilder(converters: Converters): RoomDatabase.Builder<MusicDatabase> {
    val dbFilePath = appDataDirectory() + "/$DB_NAME"
    return Room.databaseBuilder<MusicDatabase>(
        name = dbFilePath,
    ).addTypeConverter(converters)
}

actual fun getDatabasePath(): String {
    return appDataDirectory() + "/$DB_NAME"
}