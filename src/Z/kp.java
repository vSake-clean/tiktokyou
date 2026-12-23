package Z;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewParent;
import androidx.recyclerview.widget.RecyclerView;
import com.ss.android.ugc.aweme.comment.model.Comment;
import com.windukk.mod.hooks.CommentSelectionHooks;
import java.lang.reflect.Field;
import java.util.ArrayList;

public final class kp extends Drawable {
    public final  RectF a;
    public final  float b;
    public final  float c;
    public final  float d;
    public final  Paint e;
    public final  float f;
    public final  Rect g;
    public final  float h;
    public final  boolean i;
    public final  float j;
    public final  float k;
    public final  Paint l;
    public final  Bitmap m;
    public final  Paint n;
    public final  RectF o;
    public final  Paint p;
    public final  Paint q;
    public final  Path r;
    public final  Paint s;
    public final  lp t;

    public kp(lp lpVar, RectF rectF, float f, float f2, float f3, Paint paint, float f4, Rect rect, float f5, boolean z, float f6, float f7, Paint paint2, Bitmap bitmap, Paint paint3, RectF rectF2, Paint paint4, Paint paint5, Path path, Paint paint6) {
        this.t = lpVar;
        this.a = rectF;
        this.b = f;
        this.c = f2;
        this.d = f3;
        this.e = paint;
        this.f = f4;
        this.g = rect;
        this.h = f5;
        this.i = z;
        this.j = f6;
        this.k = f7;
        this.l = paint2;
        this.m = bitmap;
        this.n = paint3;
        this.o = rectF2;
        this.p = paint4;
        this.q = paint5;
        this.r = path;
        this.s = paint6;
    }

    public final void draw(Canvas canvas) {
        if (this.t.t) {
            return;
        }
        for (int index = 0; index < this.t.b.getChildCount(); index++) {
            View row = this.t.b.getChildAt(index);
            RecyclerView.ViewHolder holder = this.t.b.getChildViewHolder(row);
            Comment comment = fl.a(holder);
            hp selected = comment != null ? (hp) this.t.c.get(fl.a(comment)) : null;
            if (selected == null) {
                continue;
            }
            int position = holder.getBindingAdapterPosition();
            if (position == -1) {
                position = holder.getLayoutPosition();
                if (position == -1) {
                    position = Integer.MAX_VALUE;
                }
            }
            if (position != Integer.MAX_VALUE) {
                selected.c = position;
            }
            float dx = row.getTranslationX();
            float dy = row.getTranslationY();
            float left = row.getLeft() + dx;
            float top = row.getTop() + dy;
            float right = row.getRight() + dx;
            float bottom = row.getBottom() + dy;
            this.a.set(left + this.b, top + this.c, right - this.b, bottom - this.c);
            if (this.a.width() > 0.0f && this.a.height() > 0.0f) {
                canvas.drawRoundRect(this.a, this.d, this.d, this.e);
            }
            float radius = this.f;
            View avatar = avatar(holder, row);
            float x;
            float y;
            if (avatar != null) {
                this.g.set(0, 0, avatar.getWidth(), avatar.getHeight());
                this.t.b.offsetDescendantRectToMyCoords(avatar, this.g);
                int size = Math.min(this.g.width(), this.g.height());
                radius = Math.max(this.h * 6.5f, Math.min(this.f, size * 0.26f));
                x = (this.i ? this.g.left + radius : this.g.right - radius) + dx;
                y = this.g.bottom - radius + dy;
            } else {
                x = this.i ? right - this.j : left + this.j;
                y = Math.min(this.j + top, (top + bottom) * 0.5f);
            }
            canvas.drawCircle(x, y, this.k + radius, this.l);
            if (this.m != null && !this.m.isRecycled()) {
                canvas.drawCircle(x, y, radius * 0.65f, this.n);
                float half = radius * 1.05f;
                this.o.set(x - half, y - half, x + half, y + half);
                canvas.drawBitmap(this.m, (Rect) null, this.o, this.p);
            } else {
                float scale = radius / this.f;
                canvas.drawCircle(x, y, radius, this.q);
                this.r.reset();
                this.r.moveTo(x - this.h * 3.4f * scale, this.h * 0.1f * scale + y);
                this.r.lineTo(x - this.h * 0.9f * scale, this.h * 2.5f * scale + y);
                this.r.lineTo(this.h * 3.6f * scale + x, y - this.h * 2.4f * scale);
                canvas.drawPath(this.r, this.s);
            }
        }
    }

    // Finds the visible avatar view of a comment row; inlined into draw() in the bytecode.
    private static View avatar(RecyclerView.ViewHolder holder, View row) {
        synchronized (lp.class) {
            if (!CommentSelectionHooks.f) {
                CommentSelectionHooks.f = true;
                try {
                    Class holderClass = com.windukk.mod.q0.a.a();
                    ArrayList fields = new ArrayList(4);
                    for (e9 candidate : new e9[]{com.windukk.mod.q0.b, com.windukk.mod.q0.c, com.windukk.mod.q0.d, com.windukk.mod.q0.e}) {
                        try {
                            fields.add(candidate.a(holderClass));
                        } catch (Throwable th) {
                        }
                    }
                    CommentSelectionHooks.g = holderClass;
                    CommentSelectionHooks.h = (Field[]) fields.toArray(new Field[0]);
                } catch (Throwable th) {
                    Object obj = g7.a;
                    g7.a(6, String.valueOf("Comment avatar field resolution failed"), th);
                    CommentSelectionHooks.h = new Field[0];
                }
            }
        }
        if (CommentSelectionHooks.g == null || !CommentSelectionHooks.g.isInstance(holder) || CommentSelectionHooks.h == null) {
            return null;
        }
        for (Field field : CommentSelectionHooks.h) {
            try {
                Object value = field.get(holder);
                if (!(value instanceof View)) {
                    continue;
                }
                View view = (View) value;
                if (!view.isShown() || view.getWidth() <= 0 || view.getHeight() <= 0) {
                    continue;
                }
                for (ViewParent parent = view.getParent(); parent instanceof View; parent = parent.getParent()) {
                    if (parent == row) {
                        return view;
                    }
                }
            } catch (Throwable th) {
            }
        }
        return null;
    }

    @Override
    public final int getOpacity() {
        return -3;
    }

    @Override
    public final void setAlpha(int i) {
    }

    @Override
    public final void setColorFilter(ColorFilter colorFilter) {
    }
}
