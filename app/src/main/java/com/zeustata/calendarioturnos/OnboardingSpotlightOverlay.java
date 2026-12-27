package com.zeustata.calendarioturnos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Tour guiado nativo tipo Spotlight (Coach Marks) 100 % offline y sin librerias externas.
 * Oscurece la pantalla, ilumina el boton/seccion real correspondiente, hace scroll automatico
 * si hace falta y muestra una tarjeta compacta (blindada para 360px) con «Saltar introduccion».
 */
public final class OnboardingSpotlightOverlay extends FrameLayout {

    public static final class Step {
        public final View target;
        public final String title;
        public final String body;
        public final int accentColor;

        public Step(View target, String title, String body, int accentColor) {
            this.target = target;
            this.title = title;
            this.body = body;
            this.accentColor = accentColor;
        }
    }

    private final ViewGroup hostContainer;
    private final ScrollView scrollView;
    private final List<Step> steps;
    private final Runnable onFinish;
    private final SpotlightCanvasView backdrop;
    private final LinearLayout card;
    private final TextView tvStepBadge;
    private final TextView tvTitle;
    private final TextView tvBody;
    private final TextView btnSkip;
    private final TextView btnNext;

    private int currentIndex = 0;
    private boolean dismissed = false;

    public static OnboardingSpotlightOverlay show(
            ViewGroup hostContainer,
            ScrollView scrollView,
            List<Step> steps,
            Runnable onFinish
    ) {
        if (hostContainer == null || steps == null || steps.isEmpty()) return null;
        OnboardingSpotlightOverlay overlay = new OnboardingSpotlightOverlay(
                hostContainer.getContext(), hostContainer, scrollView, steps, onFinish
        );
        hostContainer.addView(
                overlay,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );
        overlay.setAlpha(0f);
        overlay.animate().alpha(1f).setDuration(220).start();
        overlay.post(() -> overlay.showStep(0));
        return overlay;
    }

    private OnboardingSpotlightOverlay(
            Context ctx,
            ViewGroup hostContainer,
            ScrollView scrollView,
            List<Step> steps,
            Runnable onFinish
    ) {
        super(ctx);
        this.hostContainer = hostContainer;
        this.scrollView = scrollView;
        this.steps = steps;
        this.onFinish = onFinish;

        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);

        backdrop = new SpotlightCanvasView(ctx);
        addView(backdrop, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Tarjeta flotante compacta blindada para 360px
        card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int padH = dp(16);
        int padV = dp(14);
        card.setPadding(padH, padV, padH, padV);
        card.setElevation(dp(12));

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#F50F172A"));
        cardBg.setCornerRadius(dp(18));
        cardBg.setStroke(dp(1.5f), Color.parseColor("#6638BDF8"));
        card.setBackground(cardBg);

        tvStepBadge = new TextView(ctx);
        tvStepBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        tvStepBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvStepBadge.setLetterSpacing(0.08f);
        tvStepBadge.setTextColor(Color.parseColor("#38BDF8"));
        card.addView(tvStepBadge);

        tvTitle = new TextView(ctx);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvTitle.setTextColor(Color.parseColor("#F8FAFC"));
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
        );
        titleLp.topMargin = dp(4);
        card.addView(tvTitle, titleLp);

        tvBody = new TextView(ctx);
        tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tvBody.setLineSpacing(dp(2), 1.0f);
        tvBody.setTextColor(Color.parseColor("#CBD5E1"));
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
        );
        bodyLp.topMargin = dp(6);
        card.addView(tvBody, bodyLp);

        // Fila de botones 50% / 50% (cero colision en 360px)
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
        );
        actionsLp.topMargin = dp(14);

        btnSkip = new TextView(ctx);
        btnSkip.setText("Saltar introducción");
        btnSkip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        btnSkip.setTypeface(Typeface.DEFAULT_BOLD);
        btnSkip.setTextColor(Color.parseColor("#94A3B8"));
        btnSkip.setGravity(Gravity.CENTER);
        btnSkip.setPadding(dp(8), dp(10), dp(8), dp(10));
        GradientDrawable skipBg = new GradientDrawable();
        skipBg.setColor(Color.parseColor("#1E293B"));
        skipBg.setCornerRadius(dp(12));
        skipBg.setStroke(dp(1), Color.parseColor("#334155"));
        btnSkip.setBackground(skipBg);
        btnSkip.setOnClickListener(v -> dismiss());

        LinearLayout.LayoutParams skipLp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        skipLp.setMarginEnd(dp(6));
        actions.addView(btnSkip, skipLp);

        btnNext = new TextView(ctx);
        btnNext.setText("Siguiente →");
        btnNext.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        btnNext.setTypeface(Typeface.DEFAULT_BOLD);
        btnNext.setTextColor(Color.WHITE);
        btnNext.setGravity(Gravity.CENTER);
        btnNext.setPadding(dp(10), dp(10), dp(10), dp(10));
        GradientDrawable nextBg = new GradientDrawable();
        nextBg.setColor(Color.parseColor("#0284C7"));
        nextBg.setCornerRadius(dp(12));
        btnNext.setBackground(nextBg);
        btnNext.setOnClickListener(v -> {
            if (currentIndex + 1 < steps.size()) {
                showStep(currentIndex + 1);
            } else {
                dismiss();
            }
        });

        LinearLayout.LayoutParams nextLp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        nextLp.setMarginStart(dp(6));
        actions.addView(btnNext, nextLp);

        card.addView(actions, actionsLp);

        LayoutParams cardLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cardLp.leftMargin = dp(16);
        cardLp.rightMargin = dp(16);
        addView(card, cardLp);
    }

    private void showStep(int index) {
        if (dismissed || index < 0 || index >= steps.size()) return;
        currentIndex = index;
        Step step = steps.get(index);

        tvStepBadge.setText("PASO " + (index + 1) + " DE " + steps.size());
        tvStepBadge.setTextColor(step.accentColor);
        tvTitle.setText(step.title);
        tvBody.setText(step.body);
        btnNext.setText(index == steps.size() - 1 ? "¡Entendido! ✓" : "Siguiente →");

        if (scrollView != null && step.target != null) {
            int targetTopInScroll = computeTopRelativeToScroll(step.target);
            int desiredY = Math.max(0, targetTopInScroll - dp(120));
            scrollView.smoothScrollTo(0, desiredY);
            postDelayed(() -> updateHighlight(step), 220);
        } else {
            post(() -> updateHighlight(step));
        }
    }

    private int computeTopRelativeToScroll(View target) {
        int y = 0;
        View cur = target;
        while (cur != null && cur != scrollView && cur.getParent() instanceof View) {
            y += cur.getTop();
            cur = (View) cur.getParent();
        }
        return y;
    }

    private void updateHighlight(Step step) {
        if (dismissed) return;
        int[] hostLoc = new int[2];
        hostContainer.getLocationOnScreen(hostLoc);

        RectF rect = null;
        if (step.target != null && step.target.getWidth() > 0 && step.target.getHeight() > 0) {
            int[] tLoc = new int[2];
            step.target.getLocationOnScreen(tLoc);
            float pad = dp(6);
            float left = Math.max(dp(4), (tLoc[0] - hostLoc[0]) - pad);
            float top = Math.max(dp(4), (tLoc[1] - hostLoc[1]) - pad);
            float right = Math.min(getWidth() - dp(4), (tLoc[0] - hostLoc[0]) + step.target.getWidth() + pad);
            float bottom = Math.min(getHeight() - dp(4), (tLoc[1] - hostLoc[1]) + step.target.getHeight() + pad);
            rect = new RectF(left, top, right, bottom);
        }

        backdrop.setHighlight(rect, step.accentColor);

        // Colocar la tarjeta arriba o abajo segun donde haya mas espacio libre
        card.measure(
                MeasureSpec.makeMeasureSpec(Math.max(1, getWidth() - dp(32)), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        );
        int cardH = card.getMeasuredHeight();
        int totalH = getHeight();
        int margin = dp(16);
        int topMargin;

        if (rect == null) {
            topMargin = Math.max(margin, (totalH - cardH) / 2);
        } else {
            float spaceBelow = totalH - rect.bottom - margin * 2;
            float spaceAbove = rect.top - margin * 2;
            if (spaceBelow >= cardH) {
                topMargin = Math.round(rect.bottom + dp(14));
            } else if (spaceAbove >= cardH) {
                topMargin = Math.round(rect.top - cardH - dp(14));
            } else {
                topMargin = Math.max(margin, totalH - cardH - dp(24));
            }
        }
        topMargin = Math.max(dp(36), Math.min(totalH - cardH - dp(20), topMargin));

        LayoutParams lp = (LayoutParams) card.getLayoutParams();
        lp.topMargin = topMargin;
        card.setLayoutParams(lp);
    }

    public void dismiss() {
        if (dismissed) return;
        dismissed = true;
        animate().alpha(0f).setDuration(180).withEndAction(() -> {
            if (getParent() instanceof ViewGroup) {
                ((ViewGroup) getParent()).removeView(this);
            }
            if (onFinish != null) onFinish.run();
        }).start();
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()
        ));
    }

    private final class SpotlightCanvasView extends View {
        private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private RectF highlightRect;
        private final float cornerRadius;

        SpotlightCanvasView(Context ctx) {
            super(ctx);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            scrimPaint.setColor(Color.parseColor("#D4050B16"));
            clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(2.5f));
            borderPaint.setColor(Color.parseColor("#38BDF8"));
            cornerRadius = dp(16);
        }

        void setHighlight(RectF rect, int accentColor) {
            this.highlightRect = rect;
            borderPaint.setColor(accentColor);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawRect(0, 0, getWidth(), getHeight(), scrimPaint);
            if (highlightRect != null) {
                canvas.drawRoundRect(highlightRect, cornerRadius, cornerRadius, clearPaint);
                canvas.drawRoundRect(highlightRect, cornerRadius, cornerRadius, borderPaint);
            }
        }
    }
}
