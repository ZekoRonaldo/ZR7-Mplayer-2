package com.example.audioplayer.data

import android.content.Context
import com.example.audioplayer.domain.CustomLists
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The lists he builds, in the app's own database.
 *
 * A list is its name, whether its rules all have to hold, and the rules in order. The tables are
 * made the first time they are asked for, so an existing library gains this without a schema
 * version moving and without anything already stored being touched.
 */
@Singleton
class CustomListRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private fun database(): androidx.sqlite.db.SupportSQLiteDatabase =
        AppDatabase.getDatabase(context).openHelper.writableDatabase

    private fun ensureTables() {
        database().execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_lists` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `matchAll` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
        database().execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_list_rules` (" +
                "`listId` TEXT NOT NULL, `position` INTEGER NOT NULL, `field` TEXT NOT NULL, " +
                "`match` TEXT NOT NULL, `value` TEXT NOT NULL, " +
                "PRIMARY KEY(`listId`, `position`))"
        )
    }

    suspend fun all(): List<CustomLists.CustomList> = withContext(Dispatchers.IO) {
        runCatching {
            ensureTables()
            val lists = ArrayList<CustomLists.CustomList>()
            database()
                .query("SELECT id, name, matchAll FROM custom_lists ORDER BY name")
                .use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getString(0)
                        lists.add(
                            CustomLists.CustomList(
                                id = id,
                                name = cursor.getString(1),
                                rules = rulesFor(id),
                                matchAll = cursor.getInt(2) != 0
                            )
                        )
                    }
                }
            lists
        }.getOrDefault(emptyList())
    }

    private fun rulesFor(listId: String): List<CustomLists.Rule> {
        val rules = ArrayList<CustomLists.Rule>()
        database()
            .query(
                "SELECT field, `match`, value FROM custom_list_rules WHERE listId = ? ORDER BY position",
                arrayOf<Any>(listId)
            )
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val field = CustomLists.Field.values()
                        .firstOrNull { it.id == cursor.getString(0) } ?: continue
                    val match = CustomLists.Match.of(cursor.getString(1)) ?: continue
                    rules.add(CustomLists.Rule(field, match, cursor.getString(2)))
                }
            }
        return rules
    }

    suspend fun save(list: CustomLists.CustomList) = withContext(Dispatchers.IO) {
        runCatching {
            ensureTables()
            database().execSQL(
                "INSERT OR REPLACE INTO custom_lists (id, name, matchAll) VALUES (?, ?, ?)",
                arrayOf<Any>(list.id, list.name, if (list.matchAll) 1 else 0)
            )
            database().execSQL(
                "DELETE FROM custom_list_rules WHERE listId = ?",
                arrayOf<Any>(list.id)
            )
            list.rules.forEachIndexed { position, rule ->
                database().execSQL(
                    "INSERT INTO custom_list_rules (listId, position, field, `match`, value) " +
                        "VALUES (?, ?, ?, ?, ?)",
                    arrayOf<Any>(
                        list.id,
                        position,
                        rule.field.id,
                        rule.match.id,
                        rule.value
                    )
                )
            }
        }
        Unit
    }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        runCatching {
            ensureTables()
            database().execSQL("DELETE FROM custom_list_rules WHERE listId = ?", arrayOf<Any>(id))
            database().execSQL("DELETE FROM custom_lists WHERE id = ?", arrayOf<Any>(id))
        }
        Unit
    }
}
