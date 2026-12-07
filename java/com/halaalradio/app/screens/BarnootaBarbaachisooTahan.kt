
package com.halaalradio.app.screens

import android.content.Context
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout

import com.halaalradio.app.screens.home.lessons.FullScreenLessonDialog
import com.halaalradio.app.screens.home.lessons.LessonFolderSection

class BarnootaBarbaachisooTahan(
    private val context: Context
) {

    // =============================================
    // PUBLIC CARDS - MAIN ACTIVITY COMPATIBILITY
    // =============================================

    lateinit var cardTaharah: View
        private set

    lateinit var cardWudu: View
        private set

    lateinit var cardPrayerGuide: View
        private set

    lateinit var cardZikr: View
        private set

    lateinit var cardPrayerReminder: View
        private set

    lateinit var cardZakat: View
        private set

    lateinit var cardGaailaIslaamaa: View
        private set

    // =============================================
    // PUBLIC FOLDER VIEWS
    // =============================================

    lateinit var folderBox: LinearLayout
        private set

    lateinit var circle3DButton: LinearLayout
        private set

    lateinit var folderGrid: GridLayout
        private set

    // =============================================
    // FULL SCREEN DIALOG
    // =============================================

    private var fullScreenLessonDialog: FullScreenLessonDialog? = null

    // =============================================
    // CREATE FOLDER GRID
    // =============================================

    fun createFolderGrid(
        onTaharahClick: () -> Unit,
        onWuduClick: () -> Unit,
        onPrayerGuideClick: () -> Unit,
        onZikrClick: () -> Unit,
        onPrayerReminderClick: () -> Unit,
        onZakatClick: () -> Unit,
        onGaailaClick: () -> Unit
    ): View {

        // CREATE SECTION

        val result = LessonFolderSection.create(
            context = context,

            onTaharahClick = onTaharahClick,
            onWuduClick = onWuduClick,
            onPrayerGuideClick = onPrayerGuideClick,
            onZikrClick = onZikrClick,
            onPrayerReminderClick = onPrayerReminderClick,
            onZakatClick = onZakatClick,
            onGaailaClick = onGaailaClick
        )

        // CONNECT PUBLIC VIEWS

        folderBox = result.folderBox
        circle3DButton = result.circle3DButton
        folderGrid = result.folderGrid

        cardTaharah = result.cardTaharah
        cardWudu = result.cardWudu
        cardPrayerGuide = result.cardPrayerGuide
        cardZikr = result.cardZikr
        cardPrayerReminder = result.cardPrayerReminder
        cardZakat = result.cardZakat
        cardGaailaIslaamaa = result.cardGaailaIslaamaa

        // CREATE FULL SCREEN DIALOG

        fullScreenLessonDialog = FullScreenLessonDialog(
            context,
            folderGrid
        )

        // OPEN FULL SCREEN

        circle3DButton.setOnClickListener {
            fullScreenLessonDialog?.show()
        }

        return folderBox
    }
}
