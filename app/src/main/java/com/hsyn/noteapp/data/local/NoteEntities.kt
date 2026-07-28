package com.hsyn.noteapp.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.util.Locale

/**
 * Bir not. Uygulamanin ana veri birimi.
 *
 * [rawOcrText] ve [summary] bilerek null olabilir: bir not elle de yazilabilir
 * (o zaman OCR metni yoktur) ve ozet henuz cikarilmamis olabilir.
 */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val title: String,
    val content: String,

    /** Fotograftan okunan ham OCR ciktisi. Duzeltme oncesi hali, karsilastirma icin saklanir. */
    val rawOcrText: String? = null,

    /** Yapay zeka tarafindan uretilen ozet. Henuz uretilmediyse null. */
    val summary: String? = null,

    /**
     * Arama icin onceden kucuk harfe cevrilmis "baslik + icerik".
     *
     * Neden ayri bir sutun: SQLite'in LIKE operatoru sadece ASCII harflerde
     * buyuk/kucuk harf ayrimi yapmaz. Turkce'de "İ" ile "i", "I" ile "ı"
     * eslesmez. Bu yuzden hem kaydederken hem ararken Turkce yerel ayariyla
     * kucuk harfe ceviriyoruz.
     */
    val searchText: String,

    val createdAt: Long,
    val updatedAt: Long,
) {
    companion object {
        private val TURKISH = Locale.forLanguageTag("tr")

        /** Arama sutununu ve arama sorgusunu ayni kurala gore normallestirir. */
        fun normalizeForSearch(vararg parts: String): String =
            parts.joinToString(" ").lowercase(TURKISH)
    }
}

/** Ders / konu etiketi. Ornek: "Matematik", "Veri Yapilari". */
@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)],
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val name: String,

    /** Temadaki etiket renk paletindeki sira. Renk kodu degil, indeks tutulur ki tema degisince renk de uysun. */
    val colorIndex: Int = 0,
)

/**
 * Not <-> etiket coka-coka iliskisi.
 *
 * Not veya etiket silindiginde bu satirlar da otomatik silinsin diye CASCADE kullanildi;
 * aksi halde silinmis kayitlara isaret eden oksuz satirlar kalirdi.
 */
@Entity(
    tableName = "note_tag_cross_ref",
    primaryKeys = ["noteId", "tagId"],
    indices = [Index("tagId")],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class NoteTagCrossRef(
    val noteId: Long,
    val tagId: Long,
)

/** Bir not ve ona bagli etiketler; liste ekraninda tek sorguda cekmek icin. */
data class NoteWithTags(
    @Embedded val note: NoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = NoteTagCrossRef::class,
            parentColumn = "noteId",
            entityColumn = "tagId",
        ),
    )
    val tags: List<TagEntity>,
)
