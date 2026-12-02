package com.nestcat.app.util

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.nestcat.app.R

object Fonts {

    /** 霞鹜文楷,给编辑器里的文字贴纸用 */
    fun wenKai(context: Context): Typeface =
        ResourcesCompat.getFont(context, R.font.lxgw_wenkai_regular) ?: Typeface.SANS_SERIF
}
