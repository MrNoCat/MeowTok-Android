package com.m3owmeres.meowtok.core

import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

object MeowReflect {
    fun findClassAny(cl: ClassLoader, vararg names: String): Class<*>? {
        for (n in names) {
            val c = XposedHelpers.findClassIfExists(n, cl)
            if (c != null) return c
        }
        return null
    }

    fun hookAllSafe(clazz: Class<*>?, methodName: String, callback: XC_MethodHook): Int {
        if (clazz == null) return 0
        return try {
            XposedBridge.hookAllMethods(clazz, methodName, callback).size
        } catch (t: Throwable) {
            MeowLogger.error("hookAllSafe ${clazz.simpleName}.$methodName", t)
            0
        }
    }

    fun hookAllConstructorsSafe(clazz: Class<*>?, callback: XC_MethodHook): Int {
        if (clazz == null) return 0
        return try {
            XposedBridge.hookAllConstructors(clazz, callback).size
        } catch (t: Throwable) {
            MeowLogger.error("hookAllConstructorsSafe ${clazz.simpleName}", t)
            0
        }
    }

    fun getFieldAny(obj: Any?, vararg names: String): Any? {
        if (obj == null) return null
        for (n in names) {
            try {
                val v = XposedHelpers.getObjectField(obj, n)
                if (v != null) return v
            } catch (_: Throwable) {
            }
        }
        return null
    }

    fun getStringAny(obj: Any?, vararg names: String): String? {
        val v = getFieldAny(obj, *names)
        if (v is String && v.isNotBlank()) return v
        for (n in names) {
            val getter = "get" + n.replaceFirstChar { it.uppercaseChar() }
            try {
                val res = XposedHelpers.callMethod(obj, getter)
                if (res is String && res.isNotBlank()) return res
            } catch (_: Throwable) {
            }
        }
        return null
    }

    fun callAny(obj: Any?, vararg methodNames: String): Any? {
        if (obj == null) return null
        for (m in methodNames) {
            try {
                val v = XposedHelpers.callMethod(obj, m)
                if (v != null) return v
            } catch (_: Throwable) {
            }
        }
        return null
    }
}
