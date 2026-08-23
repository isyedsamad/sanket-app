package com.appitor.sankethelp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;

public class RadarView extends View {
    private Paint gridPaint;
    private Paint sweepPaint;
    private Paint textPaint;
    private Paint blipPaint;
    private float sweepAngle = 0;
    
    private final float[] blipAngles = {135f, 315f};
    private final float[] blipRadii = {0.6f, 0.7f};
    private final float[] blipAlphas = {0f, 0f};
    private final int[] blipColors = {Color.parseColor("#EEDD82"), Color.parseColor("#FF8A80")};

    public RadarView(Context context) {
        super(context);
        init();
    }

    public RadarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.parseColor("#2C1417"));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(2f);

        sweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        sweepPaint.setStyle(Paint.Style.FILL);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#7A8B7B"));
        textPaint.setTextSize(30f);
        textPaint.setTypeface(android.graphics.Typeface.MONOSPACE);

        blipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        blipPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        int width = getWidth();
        int height = getHeight();
        float cx = width / 2f;
        float cy = height / 2f;
        float maxRadius = Math.min(width, height) / 2f - 40f;

        boolean isNightMode = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;

        int bgColor = isNightMode ? Color.parseColor("#0A0B10") : Color.parseColor("#F4F5F9");
        int gridColor = isNightMode ? Color.parseColor("#59FF5252") : Color.parseColor("#FFCDD2");

        canvas.drawColor(bgColor);

        gridPaint.setStyle(Paint.Style.FILL);
        gridPaint.setColor(bgColor);
        canvas.drawRect(0, 0, width, height, gridPaint);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setColor(gridColor);
        canvas.drawRect(10, 10, width - 10, height - 10, gridPaint);

        canvas.drawCircle(cx, cy, maxRadius, gridPaint);
        canvas.drawCircle(cx, cy, maxRadius * 0.66f, gridPaint);
        canvas.drawCircle(cx, cy, maxRadius * 0.33f, gridPaint);

        canvas.drawLine(cx - maxRadius, cy, cx + maxRadius, cy, gridPaint);
        canvas.drawLine(cx, cy - maxRadius, cx, cy + maxRadius, gridPaint);

        canvas.save();
        canvas.rotate(sweepAngle, cx, cy);
        int[] colors = {0x00000000, 0x00000000, 0x33FF5252, 0x00000000};
        float[] positions = {0f, 0.4f, 0.98f, 1f};
        SweepGradient gradient = new SweepGradient(cx, cy, colors, positions);
        sweepPaint.setShader(gradient);
        canvas.drawCircle(cx, cy, maxRadius, sweepPaint);
        canvas.restore();

        sweepAngle = (sweepAngle + 1.5f) % 360;

        for (int i = 0; i < blipAngles.length; i++) {
            float angleDiff = (sweepAngle - blipAngles[i] + 360) % 360;
            if (angleDiff < 5) {
                blipAlphas[i] = 1.0f;
            } else {
                blipAlphas[i] = Math.max(0f, blipAlphas[i] - 0.008f);
            }

            if (blipAlphas[i] > 0) {
                float rad = maxRadius * blipRadii[i];
                float bx = cx + rad * (float) Math.cos(Math.toRadians(blipAngles[i]));
                float by = cy + rad * (float) Math.sin(Math.toRadians(blipAngles[i]));
                
                blipPaint.setColor(blipColors[i]);
                blipPaint.setAlpha((int) (blipAlphas[i] * 255));
                canvas.drawCircle(bx, by, 15f, blipPaint);
            }
        }

        postInvalidateDelayed(16);
    }
}
