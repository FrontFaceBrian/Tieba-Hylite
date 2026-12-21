package com.huanchengfly.tieba.post.database

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val MIGRATION_43_44 = Migration(43, 44) { db ->
    // Phase 483: private-message rows gain an owning
    // account. Existing rows keep ownerUid = '' and are
    // claimed by the account active at first use (see
    // ImMessageDao.claimLegacy*); unclaimed rows never
    // surface in any account.
    db.execSQL("CREATE TABLE IF NOT EXISTS `im_peer_new` (`ownerUid` TEXT NOT NULL, `peerId` INTEGER NOT NULL, `name` TEXT NOT NULL, `portrait` TEXT NOT NULL, `groupId` INTEGER NOT NULL, `lastLocalId` INTEGER NOT NULL, `pinned` INTEGER NOT NULL, `hiddenUntilMsgId` INTEGER NOT NULL, PRIMARY KEY(`ownerUid`, `peerId`))")
    db.execSQL("INSERT OR IGNORE INTO `im_peer_new` (`ownerUid`, `peerId`, `name`, `portrait`, `groupId`, `lastLocalId`, `pinned`, `hiddenUntilMsgId`) SELECT '', `peerId`, `name`, `portrait`, `groupId`, `lastLocalId`, `pinned`, `hiddenUntilMsgId` FROM `im_peer`")
    db.execSQL("DROP TABLE IF EXISTS `im_peer`")
    db.execSQL("ALTER TABLE `im_peer_new` RENAME TO `im_peer`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `im_own_message_new` (`ownerUid` TEXT NOT NULL, `peerId` INTEGER NOT NULL, `msgId` INTEGER NOT NULL, `msgType` INTEGER NOT NULL, `content` TEXT NOT NULL, `createTime` INTEGER NOT NULL, PRIMARY KEY(`ownerUid`, `peerId`, `msgId`))")
    db.execSQL("INSERT OR IGNORE INTO `im_own_message_new` (`ownerUid`, `peerId`, `msgId`, `msgType`, `content`, `createTime`) SELECT '', `peerId`, `msgId`, `msgType`, `content`, `createTime` FROM `im_own_message`")
    db.execSQL("DROP TABLE IF EXISTS `im_own_message`")
    db.execSQL("ALTER TABLE `im_own_message_new` RENAME TO `im_own_message`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `im_peer_message_new` (`ownerUid` TEXT NOT NULL, `peerId` INTEGER NOT NULL, `msgId` INTEGER NOT NULL, `msgType` INTEGER NOT NULL, `content` TEXT NOT NULL, `createTime` INTEGER NOT NULL, PRIMARY KEY(`ownerUid`, `peerId`, `msgId`))")
    db.execSQL("INSERT OR IGNORE INTO `im_peer_message_new` (`ownerUid`, `peerId`, `msgId`, `msgType`, `content`, `createTime`) SELECT '', `peerId`, `msgId`, `msgType`, `content`, `createTime` FROM `im_peer_message`")
    db.execSQL("DROP TABLE IF EXISTS `im_peer_message`")
    db.execSQL("ALTER TABLE `im_peer_message_new` RENAME TO `im_peer_message`")
}

private val MIGRATION_42_43 = Migration(42, 43) { db ->
    // Phase 284: cached counterpart private messages.
    db.execSQL("CREATE TABLE IF NOT EXISTS `im_peer_message` (`peerId` INTEGER NOT NULL, `msgId` INTEGER NOT NULL, `msgType` INTEGER NOT NULL, `content` TEXT NOT NULL, `createTime` INTEGER NOT NULL, PRIMARY KEY(`peerId`, `msgId`))")
}

private val MIGRATION_41_42 = Migration(41, 42) { db ->
    // Phase 157: conversation pinning + delete watermark
    // on the per-peer private-message bookkeeping.
    db.execSQL("ALTER TABLE `im_peer` ADD COLUMN `pinned` INTEGER NOT NULL DEFAULT 0")
    db.execSQL("ALTER TABLE `im_peer` ADD COLUMN `hiddenUntilMsgId` INTEGER NOT NULL DEFAULT 0")
}

private val MIGRATION_40_41 = Migration(40, 41) { db ->
    // Phase 151: private-message bookkeeping moves into
    // Room (own sent messages + per-peer snapshots).
    db.execSQL("CREATE TABLE IF NOT EXISTS `im_own_message` (`peerId` INTEGER NOT NULL, `msgId` INTEGER NOT NULL, `msgType` INTEGER NOT NULL, `content` TEXT NOT NULL, `createTime` INTEGER NOT NULL, PRIMARY KEY(`peerId`, `msgId`))")
    db.execSQL("CREATE TABLE IF NOT EXISTS `im_peer` (`peerId` INTEGER NOT NULL, `name` TEXT NOT NULL, `portrait` TEXT NOT NULL, `groupId` INTEGER NOT NULL, `lastLocalId` INTEGER NOT NULL, PRIMARY KEY(`peerId`))")
}

private val MIGRATION_39_40 = Migration(39, 40) { db ->
    db.execSQL("CREATE TABLE IF NOT EXISTS `draft_new` (`id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, `hash` TEXT NOT NULL, `content` TEXT NOT NULL)")
    db.execSQL("INSERT OR REPLACE INTO `draft_new` (`id`, `hash`, `content`) SELECT `id`, `hash`, `content` FROM `draft` WHERE `id` IN (SELECT MAX(`id`) FROM `draft` GROUP BY `hash`)")
    db.execSQL("DROP TABLE IF EXISTS `draft`")
    db.execSQL("ALTER TABLE `draft_new` RENAME TO `draft`")
    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_draft_hash` ON `draft` (`hash`)")
}

private val MIGRATION_38_39 = Migration(38, 39) { db ->
    // 1. 重建 account 表
    db.execSQL("ALTER TABLE `account` RENAME TO `account_old`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `account` (`id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, `uid` TEXT NOT NULL, `name` TEXT NOT NULL, `bduss` TEXT NOT NULL, `tbs` TEXT NOT NULL, `portrait` TEXT NOT NULL, `stoken` TEXT NOT NULL, `cookie` TEXT NOT NULL, `nameshow` TEXT, `intro` TEXT, `sex` TEXT, `fansnum` TEXT, `postnum` TEXT, `threadnum` TEXT, `concernnum` TEXT, `tbage` TEXT, `age` TEXT, `birthdayshowstatus` TEXT, `birthdaytime` TEXT, `constellation` TEXT, `tiebauid` TEXT, `loadsuccess` INTEGER NOT NULL, `uuid` TEXT, `zid` TEXT)")
    db.execSQL("INSERT INTO `account` (`id`, `uid`, `name`, `bduss`, `tbs`, `portrait`, `stoken`, `cookie`, `nameshow`, `intro`, `sex`, `fansnum`, `postnum`, `threadnum`, `concernnum`, `tbage`, `age`, `birthdayshowstatus`, `birthdaytime`, `constellation`, `tiebauid`, `loadsuccess`, `uuid`, `zid`) SELECT `id`, IFNULL(`uid`, ''), IFNULL(`name`, ''), IFNULL(`bduss`, ''), IFNULL(`tbs`, ''), IFNULL(`portrait`, ''), IFNULL(`stoken`, ''), IFNULL(`cookie`, ''), `nameshow`, `intro`, `sex`, `fansnum`, `postnum`, `threadnum`, `concernnum`, `tbage`, `age`, `birthdayshowstatus`, `birthdaytime`, `constellation`, `tiebauid`, IFNULL(`loadsuccess`, 0), `uuid`, `zid` FROM `account_old`")
    db.execSQL("DROP TABLE IF EXISTS `account_old`")

    // 2. 重建 draft 表
    db.execSQL("ALTER TABLE `draft` RENAME TO `draft_old`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `draft` (`id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, `hash` TEXT NOT NULL, `content` TEXT NOT NULL)")
    db.execSQL("INSERT INTO `draft` (`id`, `hash`, `content`) SELECT `id`, IFNULL(`hash`, ''), IFNULL(`content`, '') FROM `draft_old`")
    db.execSQL("DROP TABLE IF EXISTS `draft_old`")

    // 3. 重建 history 表
    db.execSQL("ALTER TABLE `history` RENAME TO `history_old`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `history` (`id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, `title` TEXT NOT NULL, `data` TEXT NOT NULL, `type` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, `count` INTEGER NOT NULL, `extras` TEXT, `avatar` TEXT, `username` TEXT)")
    db.execSQL("INSERT INTO `history` (`id`, `title`, `data`, `type`, `timestamp`, `count`, `extras`, `avatar`, `username`) SELECT `id`, IFNULL(`title`, ''), IFNULL(`data`, ''), IFNULL(`type`, 0), IFNULL(`timestamp`, 0), IFNULL(`count`, 0), `extras`, `avatar`, `username` FROM `history_old`")
    db.execSQL("DROP TABLE IF EXISTS `history_old`")

    // 4. 重建 block 表
    db.execSQL("ALTER TABLE `block` RENAME TO `block_old`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `block` (`id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, `category` INTEGER NOT NULL, `type` INTEGER NOT NULL, `keywords` TEXT, `username` TEXT, `uid` TEXT, `isregex` INTEGER NOT NULL)")
    db.execSQL("INSERT INTO `block` (`id`, `category`, `type`, `keywords`, `username`, `uid`, `isregex`) SELECT `id`, IFNULL(`category`, 0), IFNULL(`type`, 0), `keywords`, `username`, `uid`, IFNULL(`isregex`, 0) FROM `block_old`")
    db.execSQL("DROP TABLE IF EXISTS `block_old`")

    // 5. 重建 topforum 表
    db.execSQL("ALTER TABLE `topforum` RENAME TO `topforum_old`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `topforum` (`id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, `forumid` TEXT NOT NULL)")
    db.execSQL("INSERT INTO `topforum` (`id`, `forumid`) SELECT `id`, IFNULL(`forumid`, '') FROM `topforum_old`")
    db.execSQL("DROP TABLE IF EXISTS `topforum_old`")

    // 6. 重建 searchhistory 表
    db.execSQL("ALTER TABLE `searchhistory` RENAME TO `searchhistory_old`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `searchhistory` (`id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, `content` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)")
    db.execSQL("INSERT INTO `searchhistory` (`id`, `content`, `timestamp`) SELECT `id`, IFNULL(`content`, ''), IFNULL(`timestamp`, 0) FROM `searchhistory_old`")
    db.execSQL("DROP TABLE IF EXISTS `searchhistory_old`")

    // 7. 重建 searchposthistory 表
    db.execSQL("ALTER TABLE `searchposthistory` RENAME TO `searchposthistory_old`")
    db.execSQL("CREATE TABLE IF NOT EXISTS `searchposthistory` (`id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, `content` TEXT NOT NULL, `forumname` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)")
    db.execSQL("INSERT INTO `searchposthistory` (`id`, `content`, `forumname`, `timestamp`) SELECT `id`, IFNULL(`content`, ''), IFNULL(`forumname`, ''), IFNULL(`timestamp`, 0) FROM `searchposthistory_old`")
    db.execSQL("DROP TABLE IF EXISTS `searchposthistory_old`")
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "tblite.db")
            .addMigrations(MIGRATION_38_39, MIGRATION_39_40, MIGRATION_40_41, MIGRATION_41_42, MIGRATION_42_43, MIGRATION_43_44)
            .build()
    }

    @Provides
    fun provideAccountDao(db: AppDatabase) = db.accountDao()

    @Provides
    fun provideDraftDao(db: AppDatabase) = db.draftDao()

    @Provides
    fun provideHistoryDao(db: AppDatabase) = db.historyDao()

    @Provides
    fun provideBlockDao(db: AppDatabase) = db.blockDao()

    @Provides
    fun provideTopForumDao(db: AppDatabase) = db.topForumDao()

    @Provides
    fun provideSearchHistoryDao(db: AppDatabase) = db.searchHistoryDao()

    @Provides
    fun provideSearchPostHistoryDao(db: AppDatabase) = db.searchPostHistoryDao()

    @Provides
    fun provideImMessageDao(db: AppDatabase) = db.imMessageDao()
}
