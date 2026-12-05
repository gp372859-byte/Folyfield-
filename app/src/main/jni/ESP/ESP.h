#ifndef ESP_H
#define ESP_H

#include <jni.h>

// NOTE: needs Vector2, Color and Rect to be included before this header
// (same as before).
//
// Fixes vs the old version:
//  * every GetObjectClass / NewStringUTF result is released with DeleteLocalRef.
//    The old code leaked several local refs per draw call; ART aborts when the
//    local reference table passes 512 entries (many enemies + box + line + text
//    in one frame is enough).
//  * jmethodIDs of the view are looked up once and cached.
//  * a failed GetMethodID no longer leaves a pending Java exception behind.

class ESP {
private:
    JNIEnv *_env = nullptr;
    jobject _cvsView = nullptr;
    jobject _cvs = nullptr;

    Vector2 _lineStart{0.0f, 0.0f};
    Vector2 _lineEnd{0.0f, 0.0f};
    bool _lineReady{false};

    // cached method ids of the ESP view class
    static inline jmethodID _mDrawLine = nullptr;
    static inline jmethodID _mDrawText = nullptr;
    static inline jmethodID _mDrawCircle = nullptr;
    static inline jmethodID _mDrawRect = nullptr;

    jmethodID viewMethod(jmethodID &cache, const char *name, const char *sig) const {
        if (cache != nullptr) return cache;
        jclass cls = _env->GetObjectClass(_cvsView);
        if (cls == nullptr) return nullptr;
        cache = _env->GetMethodID(cls, name, sig);
        _env->DeleteLocalRef(cls);
        if (_env->ExceptionCheck()) {
            _env->ExceptionClear();
            cache = nullptr;
        }
        return cache;
    }

    int canvasInt(const char *name) const {
        if (!isValid()) return 0;
        jclass cls = _env->GetObjectClass(_cvs);
        if (cls == nullptr) return 0;
        jmethodID m = _env->GetMethodID(cls, name, "()I");
        _env->DeleteLocalRef(cls);
        if (m == nullptr) {
            if (_env->ExceptionCheck()) _env->ExceptionClear();
            return 0;
        }
        return _env->CallIntMethod(_cvs, m);
    }

public:
    ESP() = default;

    ESP(JNIEnv *env, jobject cvsView, jobject cvs)
            : _env(env), _cvsView(cvsView), _cvs(cvs) {}

    bool isValid() const {
        return _env && _cvsView && _cvs;
    }

    int getWidth() const { return canvasInt("getWidth"); }

    int getHeight() const { return canvasInt("getHeight"); }

    // ---------------------------------------------------------------- line
    void SetLine(const Vector2 &start, const Vector2 &end) {
        _lineStart = start;
        _lineEnd = end;
        _lineReady = true;
    }

    void DrawLine(Color color, float thickness) {
        if (_lineReady)
            DrawLine(color, thickness, _lineStart, _lineEnd);
    }

    void DrawLine(Color color, float thickness, Vector2 start, Vector2 end) {
        if (!isValid()) return;
        jmethodID m = viewMethod(_mDrawLine, "DrawLine", "(Landroid/graphics/Canvas;IIIIFFFFF)V");
        if (m == nullptr) return;
        _env->CallVoidMethod(_cvsView, m, _cvs,
                             (int) color.a, (int) color.r, (int) color.g, (int) color.b,
                             thickness,
                             start.X, start.Y, end.X, end.Y);
    }

    // ---------------------------------------------------------------- text
    void DrawText(Color color, const char *txt, Vector2 pos, float size) {
        if (!isValid() || txt == nullptr) return;
        jmethodID m = viewMethod(_mDrawText, "DrawText", "(Landroid/graphics/Canvas;IIIILjava/lang/String;FFF)V");
        if (m == nullptr) return;
        jstring str = _env->NewStringUTF(txt);
        if (str == nullptr) {
            if (_env->ExceptionCheck()) _env->ExceptionClear();
            return;
        }
        _env->CallVoidMethod(_cvsView, m, _cvs,
                             (int) color.a, (int) color.r, (int) color.g, (int) color.b,
                             str, pos.X, pos.Y, size);
        _env->DeleteLocalRef(str);
    }

    // ------------------------------------------------------- filled circle
    void DrawFilledCircle(Color color, Vector2 pos, float radius) {
        if (!isValid()) return;
        jmethodID m = viewMethod(_mDrawCircle, "DrawFilledCircle", "(Landroid/graphics/Canvas;IIIIFFF)V");
        if (m == nullptr) return;
        _env->CallVoidMethod(_cvsView, m, _cvs,
                             (int) color.a, (int) color.r, (int) color.g, (int) color.b,
                             pos.X, pos.Y, radius);
    }

    // --------------------------------------------------------- filled rect
    void DrawFilledRect(Color color, Rect rect) {
        if (!isValid()) return;
        jmethodID m = viewMethod(_mDrawRect, "DrawFilledRect", "(Landroid/graphics/Canvas;IIIIFFFF)V");
        if (m == nullptr) return;
        _env->CallVoidMethod(_cvsView, m, _cvs,
                             (int) color.a, (int) color.r, (int) color.g, (int) color.b,
                             rect.x, rect.y, rect.w, rect.h);
    }

    // ----------------------------------------------------------------- box
    void DrawBox(Color color, float stroke, Rect rect) {
        Vector2 v1(rect.x, rect.y);
        Vector2 v2(rect.x + rect.w, rect.y);
        Vector2 v3(rect.x + rect.w, rect.y + rect.h);
        Vector2 v4(rect.x, rect.y + rect.h);

        DrawLine(color, stroke, v1, v2);
        DrawLine(color, stroke, v2, v3);
        DrawLine(color, stroke, v3, v4);
        DrawLine(color, stroke, v4, v1);
    }

    // ---------------------------------------------------------- health bar
    void DrawHorizontalHealthBar(Vector2 screenPos, float width,
                                 float maxHealth, float currentHealth) {
        if (maxHealth <= 0.0f) return;

        screenPos -= Vector2(0.0f, 8.0f);
        DrawBox(Color(0, 0, 0, 255), 3, Rect(screenPos.X, screenPos.Y, width + 2, 5.0f));

        screenPos += Vector2(1.0f, 1.0f);

        float hpWidth = (currentHealth * width) / maxHealth;
        Color clr = Color(0, 255, 0, 255);
        if (currentHealth <= maxHealth * 0.6f) clr = Color(255, 255, 0, 255);
        if (currentHealth <= maxHealth * 0.3f) clr = Color(255, 0, 0, 255);

        DrawBox(clr, 3, Rect(screenPos.X, screenPos.Y, hpWidth, 3.0f));
    }

    // ----------------------------------------------------------- crosshair
    void DrawCrosshair(Color clr, Vector2 center, float size = 20.0f) {
        float half = size * 0.5f;
        DrawLine(clr, 3, Vector2(center.X - half, center.Y), Vector2(center.X + half, center.Y));
        DrawLine(clr, 3, Vector2(center.X, center.Y - half), Vector2(center.X, center.Y + half));
    }
};

#endif // ESP_H
