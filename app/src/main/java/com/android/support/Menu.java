//Please don't replace listeners with lambda!

package com.android.support;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Service;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.text.Html;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.DigitsKeyListener;
import android.util.Base64;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Canvas;
import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;
import android.view.ViewOutlineProvider;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import java.util.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.widget.RelativeLayout.ALIGN_PARENT_LEFT;
import static android.widget.RelativeLayout.ALIGN_PARENT_RIGHT;

import org.xml.sax.ErrorHandler;

public class Menu {
    //********** Here you can easly change the menu appearance **********//

    //region Variable
    public static final String TAG = "Mod_Menu"; //Tag for logcat

    // ===== VIP PREMIUM THEME (dark + gold) =====
    final int GOLD = Color.parseColor("#3D8BFF");
    final int GOLD_DARK = Color.parseColor("#1E4FA8");
    final int BG_TOP = Color.parseColor("#0E1A36");
    final int BG_BOTTOM = Color.parseColor("#050914");
    final int PANEL = Color.parseColor("#0F1A33");

    int TEXT_COLOR = GOLD;
    int TEXT_COLOR_2 = Color.parseColor("#F2F2F7");
    int BTN_COLOR = PANEL;
    int MENU_BG_COLOR = BG_BOTTOM; //#AARRGGBB
    int MENU_FEATURE_BG_COLOR = Color.parseColor("#0D0D18"); //#AARRGGBB
    int MENU_WIDTH = 440;
    int MENU_HEIGHT = 260;
    int POS_X = 0;
    int POS_Y = 100;

    float MENU_CORNER = 28f;
    int ICON_SIZE = 65; //Change both width and height of image
    float ICON_ALPHA = 0.85f; //Transparent
    int ToggleON = Color.parseColor("#3D8BFF");
    int ToggleOFF = Color.parseColor("#5A5A6E");
    int BtnON = Color.parseColor("#1E7A34");
    int BtnOFF = Color.parseColor("#7A1E2A");
    int CategoryBG = Color.parseColor("#10244A");
    int SeekBarColor = Color.parseColor("#3D8BFF");
    int SeekBarProgressColor = Color.parseColor("#3D8BFF");
    int CheckBoxColor = Color.parseColor("#3D8BFF");
    int RadioColor = Color.parseColor("#3D8BFF");
    String NumberTxtColor = "#3D8BFF";
    //********************************************************************//

    RelativeLayout mCollapsed, mRootContainer;
    LinearLayout mExpanded, mods, mSettings, mCollapse;
    LinearLayout.LayoutParams scrlLLExpanded, scrlLL;
    WindowManager mWindowManager;
    WindowManager.LayoutParams vmParams;
    ImageView startimage;
    FrameLayout rootFrame;
    ScrollView scrollView;
    boolean stopChecking, overlayRequired;
    Context getContext;

    // ===== Animation objects =====
    VipBgDrawable vipBg, iconRing;
    ValueAnimator shimmer;
    ObjectAnimator iconPulse;


    // ======= ESP DRAW ======== //
    public static native void DrawOn(ESPView espView, Canvas canvas);
    WindowManager.LayoutParams espParams;
    ESPView overlayView;

    private int getLayoutType() {
        if (Build.VERSION.SDK_INT >= 26) {
            return 2038;
        }
        if (Build.VERSION.SDK_INT >= 24) {
            return 2002;
        }
        if (Build.VERSION.SDK_INT >= 23) {
            return 2005;
        }
        return 2003;
    }

    public void DrawCanvas() {
        WindowManager.LayoutParams layoutParams;
        this.espParams = layoutParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                this.getLayoutType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        layoutParams.gravity = Gravity.TOP | Gravity.START;
        this.espParams.x = 0;
        this.espParams.y = 100;
        this.mWindowManager.addView((View) this.overlayView, (ViewGroup.LayoutParams) this.espParams);
    }
    // ====== =ESP DRAW END ======== //


    //initialize methods from the native library
    native void Init(Context context, TextView title, TextView subTitle);

    native String Icon();

    native String IconWebViewData();

    native String[] GetFeatureList();

    native String[] SettingsList();

    native boolean IsGameLibLoaded();

    //Here we write the code for our Menu
    // Reference: https://www.androidhive.info/2016/11/android-floating-widget-like-facebook-chat-head/
    public Menu(Context context) {

        getContext = context;
        Preferences.context = context;
        rootFrame = new FrameLayout(context); // Global markup
        rootFrame.setOnTouchListener(onTouchListener());
        mRootContainer = new RelativeLayout(context); // Markup on which two markups of the icon and the menu itself will be placed
        mCollapsed = new RelativeLayout(context); // Markup of the icon (when the menu is minimized)
        mCollapsed.setVisibility(View.VISIBLE);
        mCollapsed.setAlpha(ICON_ALPHA);

        //********** The box of the mod menu **********
        mExpanded = new LinearLayout(context); // Menu markup (when the menu is expanded)
        mExpanded.setVisibility(View.GONE);
        mExpanded.setBackgroundColor(MENU_BG_COLOR);
        mExpanded.setOrientation(LinearLayout.VERTICAL);
        // mExpanded.setPadding(1, 1, 1, 1); //So borders would be visible
        mExpanded.setLayoutParams(new LinearLayout.LayoutParams(dp(MENU_WIDTH), WRAP_CONTENT));
        // Animated background: rotating neon border + drifting glow + floating sparkles
        int[] neon = new int[]{GOLD, Color.parseColor("#B040FF"), Color.parseColor("#00E5FF")};
        vipBg = new VipBgDrawable(dp(20), dp(2), BG_TOP, BG_BOTTOM, neon, 42, true);
        mExpanded.setBackground(vipBg);
        mExpanded.setPadding(dp(3), dp(3), dp(3), dp(3));

        //********** The icon to open mod menu **********
        startimage = new ImageView(context);
        startimage.setLayoutParams(new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        int applyDimension = (int) TypedValue.applyDimension(1, ICON_SIZE, context.getResources().getDisplayMetrics()); //Icon size
        startimage.getLayoutParams().height = applyDimension;
        startimage.getLayoutParams().width = applyDimension;
        //startimage.requestLayout();
        startimage.setScaleType(ImageView.ScaleType.FIT_XY);
        // Icon ke peeche ghoomta neon ring (gol clip)
        iconRing = new VipBgDrawable(dp(40), dp(2), Color.parseColor("#1A1A2E"), Color.parseColor("#05050A"),
                new int[]{GOLD, Color.parseColor("#B040FF"), Color.parseColor("#00E5FF")}, 0, false);
        startimage.setBackground(iconRing);
        startimage.setPadding(dp(5), dp(5), dp(5), dp(5));
        startimage.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        startimage.setClipToOutline(true);
        byte[] decode = Base64.decode(Icon(), 0);
        startimage.setImageBitmap(BitmapFactory.decodeByteArray(decode, 0, decode.length));
        ((ViewGroup.MarginLayoutParams) startimage.getLayoutParams()).topMargin = convertDipToPixels(10);
        //Initialize event handlers for buttons, etc.
        startimage.setOnTouchListener(onTouchListener());
        startimage.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                openMenu();
            }
        });

        //********** The icon in Webview to open mod menu **********
        WebView wView = new WebView(context); //Icon size width=\"50\" height=\"50\"
        wView.setLayoutParams(new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        int applyDimension2 = (int) TypedValue.applyDimension(1, ICON_SIZE, context.getResources().getDisplayMetrics()); //Icon size
        wView.getLayoutParams().height = applyDimension2;
        wView.getLayoutParams().width = applyDimension2;
        wView.loadData("<html>" +
                "<head></head>" +
                "<body style=\"margin: 0; padding: 0\">" +
                "<img src=\"" + IconWebViewData() + "\" width=\"" + ICON_SIZE + "\" height=\"" + ICON_SIZE + "\" >" +
                "</body>" +
                "</html>", "text/html", "utf-8");
        wView.setBackgroundColor(0x00000000); //Transparent
        wView.setAlpha(ICON_ALPHA);
  //      wView.getSettings().setAppCacheEnabled(true);
        wView.setOnTouchListener(onTouchListener());

        //********** Settings icon **********
        TextView settings = new TextView(context); //Android 5 can't show ⚙, instead show other icon instead
        settings.setText(Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M ? "⚙" : "\uD83D\uDD27");
        settings.setPadding(0, 0, dp(6), 0);
        settings.setTextColor(TEXT_COLOR);
        settings.setTypeface(Typeface.DEFAULT_BOLD);
        settings.setTextSize(20.0f);
        RelativeLayout.LayoutParams rlsettings = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rlsettings.addRule(ALIGN_PARENT_RIGHT);
        settings.setLayoutParams(rlsettings);
        settings.setOnClickListener(new View.OnClickListener() {
            boolean settingsOpen;

            @Override
            public void onClick(View v) {
                try {
                    if (pages.size() > 0) selectTab(pages.size() - 1); //Settings tab is always last
                } catch (IllegalStateException e) {
                }
            }
        });

        //********** Settings **********
        mSettings = new LinearLayout(context);
        mSettings.setOrientation(LinearLayout.VERTICAL);
        featureList(SettingsList(), mSettings);

        //********** Title **********
        RelativeLayout titleText = new RelativeLayout(context);
        titleText.setPadding(10, 5, 10, 5);
        titleText.setVerticalGravity(16);

        TextView title = new TextView(context);
        title.setTextColor(TEXT_COLOR);
        title.setTextSize(18.0f);
        title.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams rl = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rl.addRule(RelativeLayout.CENTER_HORIZONTAL);
        title.setLayoutParams(rl);

        //********** Sub title **********
        TextView subTitle = new TextView(context);
        subTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        subTitle.setMarqueeRepeatLimit(-1);
        subTitle.setSingleLine(true);
        subTitle.setSelected(true);
        subTitle.setTextColor(TEXT_COLOR);
        subTitle.setTextSize(10.0f);
        subTitle.setGravity(Gravity.CENTER);
        subTitle.setPadding(0, 0, 0, 5);

        //********** Mod menu feature list **********
        scrollView = new ScrollView(context);
        //Auto size. To set size manually, change the width and height example 500, 500
        scrlLL = new LinearLayout.LayoutParams(0, dp(MENU_HEIGHT), 1f);
        scrlLLExpanded = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1f);
        scrlLLExpanded.weight = 1.0f;
        scrollView.setLayoutParams(Preferences.isExpanded ? scrlLLExpanded : scrlLL);
        scrollView.setBackground(roundBg(Color.parseColor("#33000000"), 1, Color.parseColor("#1E3A6E"), 14));
        scrollView.setVerticalScrollBarEnabled(false);
        mods = new LinearLayout(context);
        mods.setOrientation(LinearLayout.VERTICAL);

        //********** RelativeLayout for buttons **********
        RelativeLayout relativeLayout = new RelativeLayout(context);
        relativeLayout.setPadding(10, 3, 10, 3);
        relativeLayout.setVerticalGravity(Gravity.CENTER);

        //**********  Hide/Kill button **********
        RelativeLayout.LayoutParams lParamsHideBtn = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        lParamsHideBtn.addRule(ALIGN_PARENT_LEFT);

        Button hideBtn = new Button(context);
        hideBtn.setLayoutParams(lParamsHideBtn);
        hideBtn.setBackground(roundBg(Color.parseColor("#33200A10"), 1, Color.parseColor("#FF3B4E"), 12));
        hideBtn.setText("\uD83D\uDC80  HIDE / KILL (Hold)");
        hideBtn.setTextColor(Color.parseColor("#FF5C6C"));
        hideBtn.setTextSize(12f);
        hideBtn.setTypeface(Typeface.DEFAULT_BOLD);
        hideBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                mCollapsed.setVisibility(View.VISIBLE);
                mCollapsed.setAlpha(0);
                mExpanded.animate().cancel();
                mExpanded.setVisibility(View.GONE);
                if (vipBg != null) vipBg.stop();
                if (iconRing != null) iconRing.stop();
                Toast.makeText(view.getContext(), "Icon hidden. Remember the hidden icon position", Toast.LENGTH_LONG).show();
            }
        });
        hideBtn.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View view) {
                Toast.makeText(view.getContext(), "Menu killed", Toast.LENGTH_LONG).show();
                rootFrame.removeView(mRootContainer);
                mWindowManager.removeView(rootFrame);
                return false;
            }
        });

        //********** Close button **********
        RelativeLayout.LayoutParams lParamsCloseBtn = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        lParamsCloseBtn.addRule(ALIGN_PARENT_RIGHT);

        Button closeBtn = new Button(context);
        closeBtn.setLayoutParams(lParamsCloseBtn);
        closeBtn.setBackground(roundBg(Color.parseColor("#33102A55"), 1, GOLD, 12));
        closeBtn.setText("\u2B07  MINIMIZE");
        closeBtn.setTextColor(GOLD);
        closeBtn.setTextSize(12f);
        closeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                closeMenu();
            }
        });

        //********** Adding view components **********
        mRootContainer.addView(mCollapsed);
        mRootContainer.addView(mExpanded);
        if (IconWebViewData() != null) {
            mCollapsed.addView(wView);
        } else {
            mCollapsed.addView(startimage);
        }
        titleText.addView(title);
        titleText.addView(settings);
        mExpanded.addView(titleText);
        mExpanded.addView(subTitle);
        mExpanded.addView(goldDivider());
        scrollView.addView(mods);

        // ===== Left sidebar (category tabs) + right panel (features) =====
        sidebar = new LinearLayout(context);
        sidebar.setOrientation(LinearLayout.VERTICAL);
        sidebar.setPadding(dp(2), dp(4), dp(2), dp(4));
        sidebarScroll = new ScrollView(context);
        sidebarScroll.setVerticalScrollBarEnabled(false);
        sidebarScroll.setBackground(roundBg(Color.parseColor("#33000000"), 1, Color.parseColor("#1E3A6E"), 14));
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(dp(108), MATCH_PARENT);
        sbLp.setMargins(dp(4), dp(2), dp(4), dp(2));
        sidebarScroll.setLayoutParams(sbLp);
        sidebarScroll.addView(sidebar);

        contentRow = new LinearLayout(context);
        contentRow.setOrientation(LinearLayout.HORIZONTAL);
        rowLL = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        rowLLExpanded = new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f);
        contentRow.setLayoutParams(Preferences.isExpanded ? rowLLExpanded : rowLL);
        contentRow.addView(sidebarScroll);
        contentRow.addView(scrollView);
        mExpanded.addView(contentRow);
        relativeLayout.addView(hideBtn);
        relativeLayout.addView(closeBtn);
        mExpanded.addView(relativeLayout);

        Init(context, title, subTitle);

        // VIP header
        title.setText("👑  RAJ MOD MENU  👑");
        title.setTextColor(GOLD);
        title.setTextSize(19.0f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.08f);
        title.setShadowLayer(8f, 0f, 0f, GOLD_DARK);
        title.setPadding(0, dp(4), 0, dp(2));

        // Title shimmer: gold <-> light gold
        final TextView shimmerTitle = title;
        shimmer = ValueAnimator.ofObject(new ArgbEvaluator(), GOLD, Color.parseColor("#A8CCFF"));
        shimmer.setDuration(1400);
        shimmer.setRepeatCount(ValueAnimator.INFINITE);
        shimmer.setRepeatMode(ValueAnimator.REVERSE);
        shimmer.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                shimmerTitle.setTextColor((Integer) a.getAnimatedValue());
            }
        });
        shimmer.start();

        // Collapsed icon: halka pulse + ring rotation
        iconPulse = ObjectAnimator.ofPropertyValuesHolder(mCollapsed,
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1.08f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 1.08f));
        iconPulse.setDuration(1000);
        iconPulse.setRepeatCount(ValueAnimator.INFINITE);
        iconPulse.setRepeatMode(ValueAnimator.REVERSE);
        iconPulse.start();
        if (iconRing != null) iconRing.start();

        subTitle.setText("Modded by RAJ Vishwakarma  •  Subscribe YouTube | RAJ MODEER");
        subTitle.setTextColor(Color.parseColor("#B8B8C8"));
        subTitle.setTextSize(10.0f);
        subTitle.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void ShowMenu() {
        rootFrame.addView(mRootContainer);

        final Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
            boolean viewLoaded = false;

            @Override
            public void run() {
                //If the save preferences is enabled, it will check if game lib is loaded before starting menu
                //Comment the if-else code out except startService if you want to run the app and test preferences
                if (Preferences.loadPref && !IsGameLibLoaded() && !stopChecking) {
                    if (!viewLoaded) {
                        Category(mods, "Save preferences was been enabled. Waiting for game lib to be loaded...\n\nForce load menu may not apply mods instantly. You would need to reactivate them again");
                        Button(mods, -100, "Force load menu");
                        viewLoaded = true;
                    }
                    handler.postDelayed(this, 600);
                } else {
                    if (Login.isLoggedIn(getContext)) loadFeatures();
                    else showLogin();
                }
            }
        }, 500);
    }

    // Login panel (Login.java) ya features dikhane ke liye
    private void loadFeatures() {
        mods.removeAllViews();
        pages.clear();
        tabBtns.clear();
        tabNames.clear();
        sidebar.removeAllViews();
        curTab = -1;
        tabMode = true;
        featureList(GetFeatureList(), mods);
        tabMode = false;
        finishTabs();
    }

    private void showLogin() {
        mods.removeAllViews();
        pages.clear();
        tabBtns.clear();
        tabNames.clear();
        sidebar.removeAllViews();
        curTab = -1;
        tabMode = false;
        mods.addView(Login.createPanel(getContext, overlayRequired, new Runnable() {
            @Override
            public void run() {
                loadFeatures();
            }
        }));
        finishTabs();
    }

    @SuppressLint("WrongConstant")
    public void SetWindowManagerWindowService() {
        //Variable to check later if the phone supports Draw over other apps permission
        int iparams = Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O ? 2038 : 2002;
        vmParams = new WindowManager.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, iparams, 8, -3);
        //params = new WindowManager.LayoutParams(WindowManager.LayoutParams.LAST_APPLICATION_WINDOW, 8, -3);
        vmParams.gravity = 51;
        vmParams.x = POS_X;
        vmParams.y = POS_Y;

        mWindowManager = (WindowManager) getContext.getSystemService(getContext.WINDOW_SERVICE);
        mWindowManager.addView(rootFrame, vmParams);

        overlayRequired = true;
    }

    @SuppressLint("WrongConstant")
    public void SetWindowManagerActivity() {
        vmParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                POS_X,//initialX
                POS_Y,//initialy
                WindowManager.LayoutParams.TYPE_APPLICATION,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_OVERSCAN |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                        WindowManager.LayoutParams.FLAG_SPLIT_TOUCH,
                PixelFormat.TRANSPARENT
        );
        vmParams.gravity = 51;
        vmParams.x = POS_X;
        vmParams.y = POS_Y;

        mWindowManager = ((Activity) getContext).getWindowManager();
        mWindowManager.addView(rootFrame, vmParams);
    }

    private View.OnTouchListener onTouchListener() {
        return new View.OnTouchListener() {
            final View collapsedView = mCollapsed;
            final View expandedView = mExpanded;
            private float initialTouchX, initialTouchY;
            private int initialX, initialY;

            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = vmParams.x;
                        initialY = vmParams.y;
                        initialTouchX = motionEvent.getRawX();
                        initialTouchY = motionEvent.getRawY();
                        return true;
                    case MotionEvent.ACTION_UP:
                        int rawX = (int) (motionEvent.getRawX() - initialTouchX);
                        int rawY = (int) (motionEvent.getRawY() - initialTouchY);
                        mExpanded.setAlpha(1f);
                        mCollapsed.setAlpha(1f);
                        //The check for Xdiff <10 && YDiff< 10 because sometime elements moves a little while clicking.
                        //So that is click event.
                        if (rawX < 10 && rawY < 10 && isViewCollapsed()) {
                            //When user clicks on the image view of the collapsed layout,
                            //visibility of the collapsed layout will be changed to "View.GONE"
                            //and expanded view will become visible.
                            try {
                                openMenu();
                            } catch (NullPointerException e) {

                            }
                        }
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        mExpanded.setAlpha(0.5f);
                        mCollapsed.setAlpha(0.5f);
                        //Calculate the X and Y coordinates of the view.
                        vmParams.x = initialX + ((int) (motionEvent.getRawX() - initialTouchX));
                        vmParams.y = initialY + ((int) (motionEvent.getRawY() - initialTouchY));
                        //Update the layout with new X & Y coordinate
                        mWindowManager.updateViewLayout(rootFrame, vmParams);
                        return true;
                    default:
                        return false;
                }
            }
        };
    }

    private void featureList(String[] listFT, LinearLayout linearLayout) {
        //Currently looks messy right now. Let me know if you have improvements
        int featNum, subFeat = 0;
        LinearLayout llBak = linearLayout;

        for (int i = 0; i < listFT.length; i++) {
            boolean switchedOn = false;
            //Log.i("featureList", listFT[i]);
            String feature = listFT[i];
            if (feature.contains("_True")) {
                switchedOn = true;
                feature = feature.replaceFirst("_True", "");
            }

            linearLayout = llBak;
            if (feature.contains("CollapseAdd_")) {
                //if (collapse != null)
                linearLayout = mCollapse;
                feature = feature.replaceFirst("CollapseAdd_", "");
            }
            String[] str = feature.split("_");

            //Assign feature number
            if (TextUtils.isDigitsOnly(str[0]) || str[0].matches("-[0-9]*")) {
                featNum = Integer.parseInt(str[0]);
                feature = feature.replaceFirst(str[0] + "_", "");
                subFeat++;
            } else {
                //Subtract feature number. We don't want to count ButtonLink, Category, RichTextView and RichWebView
                featNum = i - subFeat;
            }
            String[] strSplit = feature.split("_");
            switch (strSplit[0]) {
                case "Toggle":
                    Switch(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "SeekBar":
                    SeekBar(linearLayout, featNum, strSplit[1], Integer.parseInt(strSplit[2]), Integer.parseInt(strSplit[3]));
                    break;
                case "Button":
                    Button(linearLayout, featNum, strSplit[1]);
                    break;
                case "ButtonOnOff":
                    ButtonOnOff(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "Spinner":
                    TextView(linearLayout, strSplit[1]);
                    Spinner(linearLayout, featNum, strSplit[1], strSplit[2]);
                    break;
                case "InputText":
                    InputText(linearLayout, featNum, strSplit[1]);
                    break;
                case "InputValue":
                    if (strSplit.length == 3)
                        InputNum(linearLayout, featNum, strSplit[2], Integer.parseInt(strSplit[1]));
                    if (strSplit.length == 2)
                        InputNum(linearLayout, featNum, strSplit[1], 0);
                    break;
                case "CheckBox":
                    CheckBox(linearLayout, featNum, strSplit[1], switchedOn);
                    break;
                case "RadioButton":
                    RadioButton(linearLayout, featNum, strSplit[1], strSplit[2]);
                    break;
                case "Collapse":
                    Collapse(linearLayout, strSplit[1], switchedOn);
                    subFeat++;
                    break;
                case "ButtonLink":
                    subFeat++;
                    ButtonLink(linearLayout, strSplit[1], strSplit[2]);
                    break;
                case "Category":
                    subFeat++;
                    if (tabMode) {
                        llBak = newTab(strSplit[1]);
                    } else {
                        Category(linearLayout, strSplit[1]);
                    }
                    break;
                case "RichTextView":
                    subFeat++;
                    TextView(linearLayout, strSplit[1]);
                    break;
                case "RichWebView":
                    subFeat++;
                    WebTextView(linearLayout, strSplit[1]);
                    break;
            }
        }
    }

    private void Switch(LinearLayout linLayout, final int featNum, final String featName, boolean swiOn) {
        final Switch switchR = new Switch(getContext);
        ColorStateList buttonStates = new ColorStateList(
                new int[][]{
                        new int[]{-android.R.attr.state_enabled},
                        new int[]{android.R.attr.state_checked},
                        new int[]{}
                },
                new int[]{
                        Color.BLUE,
                        ToggleON, // ON
                        ToggleOFF // OFF
                }
        );
        //Set colors of the switch. Comment out if you don't like it
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                switchR.getThumbDrawable().setTintList(buttonStates);
                switchR.getTrackDrawable().setTintList(buttonStates);
            } catch (NullPointerException ex) {
                Log.d(TAG, String.valueOf(ex));
            }
        }
        switchR.setText(featName);
        switchR.setTextColor(TEXT_COLOR_2);
        switchR.setPadding(dp(12), dp(10), dp(10), dp(10));
        switchR.setBackground(cardBg());
        switchR.setLayoutParams(cardLp());
        switchR.setTextSize(13f);
        switchR.setChecked(Preferences.loadPrefBool(featName, featNum, swiOn));
        switchR.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton compoundButton, boolean bool) {
                Preferences.changeFeatureBool(featName, featNum, bool);
                switch (featNum) {
                    case -1: //Save perferences
                        Preferences.with(switchR.getContext()).writeBoolean(-1, bool);
                        if (bool == false)
                            Preferences.with(switchR.getContext()).clear(); //Clear perferences if switched off
                        break;
                    case -3:
                        Preferences.isExpanded = bool;
                        scrollView.setLayoutParams(bool ? scrlLLExpanded : scrlLL);
                        contentRow.setLayoutParams(bool ? rowLLExpanded : rowLL);
                        break;
                }
            }
        });

        linLayout.addView(switchR);
    }

    private void SeekBar(LinearLayout linLayout, final int featNum, final String featName, final int min, int max) {
        int loadedProg = Preferences.loadPrefInt(featName, featNum);
        LinearLayout linearLayout = new LinearLayout(getContext);
        linearLayout.setPadding(dp(12), dp(8), dp(12), dp(6));
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        linearLayout.setBackground(cardBg());
        linearLayout.setLayoutParams(cardLp());

        final TextView textView = new TextView(getContext);
        textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + ((loadedProg == 0) ? min : loadedProg)));
        textView.setTextColor(TEXT_COLOR_2);

        SeekBar seekBar = new SeekBar(getContext);
        seekBar.setPadding(25, 10, 35, 10);
        seekBar.setMax(max);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            seekBar.setMin(min); //setMin for Oreo and above
        seekBar.setProgress((loadedProg == 0) ? min : loadedProg);
        seekBar.getThumb().setColorFilter(SeekBarColor, PorterDuff.Mode.SRC_ATOP);
        seekBar.getProgressDrawable().setColorFilter(SeekBarProgressColor, PorterDuff.Mode.SRC_ATOP);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            public void onStopTrackingTouch(SeekBar seekBar) {
            }

            public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
                //if progress is greater than minimum, don't go below. Else, set progress
                seekBar.setProgress(i < min ? min : i);
                Preferences.changeFeatureInt(featName, featNum, i < min ? min : i);
                textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + (i < min ? min : i)));
            }
        });
        textView.setTextSize(13f);
        seekBar.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        linearLayout.addView(textView);
        linearLayout.addView(seekBar);

        linLayout.addView(linearLayout);
    }


    // ================= SIDEBAR TABS (category menu) =================
    LinearLayout sidebar, contentRow;
    ScrollView sidebarScroll;
    LinearLayout.LayoutParams rowLL, rowLLExpanded;
    final List<LinearLayout> pages = new ArrayList<>();
    final List<TextView> tabBtns = new ArrayList<>();
    final List<String> tabNames = new ArrayList<>();
    int curTab = -1;
    boolean tabMode;

    private GradientDrawable roundBg(int fill, int strokeDp, int strokeColor, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private GradientDrawable cardBg() {
        return roundBg(Color.parseColor("#66101A30"), 1, Color.parseColor("#22406E"), 12);
    }

    private GradientDrawable tabSelBg() {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#1B52C4"), Color.parseColor("#3D8BFF")});
        d.setCornerRadius(dp(10));
        return d;
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        lp.setMargins(dp(6), dp(3), dp(6), dp(3));
        return lp;
    }

    private String tabIcon(String name) {
        String n = name.toLowerCase();
        //Agar naam ke shuru me khud ka emoji/symbol hai (jaise "🔥 Hacks"), to alag icon mat lagao
        if (n.length() > 0 && !Character.isLetterOrDigit(n.charAt(0))) return "";
        if (n.contains("aim")) return "\uD83C\uDFAF";
        if (n.contains("visual") || n.contains("esp")) return "\uD83D\uDC41";
        if (n.contains("player")) return "\uD83D\uDC64";
        if (n.contains("vehicle") || n.contains("car")) return "\uD83D\uDE97";
        if (n.contains("weapon") || n.contains("gun")) return "\uD83D\uDD2B";
        if (n.contains("setting")) return "\uD83C\uDF9A";
        if (n.contains("info")) return "\u2139";
        if (n.contains("misc")) return "\u2699";
        return "\u25B8";
    }

    private LinearLayout newTab(String raw) {
        if (pages.isEmpty() && mods.getChildCount() > 0) addPage(mods, "Main");
        LinearLayout page = new LinearLayout(getContext);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, dp(4), 0, dp(4));
        addPage(page, raw);
        return page;
    }

    private void addPage(LinearLayout page, String raw) {
        final int idx = pages.size();
        pages.add(page);
        String name = Html.fromHtml(raw).toString().trim();
        tabNames.add(name);
        TextView t = new TextView(getContext);
        t.setTextSize(12.5f);
        t.setTypeface(null, Typeface.BOLD);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(dp(10), dp(10), dp(6), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        lp.setMargins(dp(3), dp(2), dp(3), dp(2));
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(idx);
            }
        });
        tabBtns.add(t);
        sidebar.addView(t);
        styleTab(idx, false);
    }

    private void styleTab(int i, boolean selected) {
        TextView t = tabBtns.get(i);
        String name = tabNames.get(i);
        String ic = tabIcon(name);
        t.setText((ic.length() > 0 ? ic + "  " : "") + name + (selected ? "  \u203A" : ""));
        t.setTextColor(selected ? Color.WHITE : Color.parseColor("#9FB0D0"));
        t.setBackground(selected ? tabSelBg() : null);
    }

    private void finishTabs() {
        if (pages.isEmpty()) addPage(mods, "Features");
        addPage(mSettings, "Settings");
        selectTab(0);
    }

    private void selectTab(int idx) {
        if (idx < 0 || idx >= pages.size()) return;
        LinearLayout page = pages.get(idx);
        scrollView.removeAllViews();
        if (page.getParent() instanceof ViewGroup) ((ViewGroup) page.getParent()).removeView(page);
        scrollView.addView(page);
        scrollView.scrollTo(0, 0);
        curTab = idx;
        for (int i = 0; i < tabBtns.size(); i++) styleTab(i, i == idx);
        staggerIn(page, dp(36));
    }

    private void staggerIn(LinearLayout list, int dx) {
        if (list == null) return;
        int n = Math.min(list.getChildCount(), 16);
        for (int i = 0; i < n; i++) {
            View v = list.getChildAt(i);
            v.animate().cancel();
            v.setAlpha(0f);
            v.setTranslationX(dx);
            v.animate().alpha(1f).translationX(0f).setStartDelay(60L + i * 45L).setDuration(300).start();
        }
    }

    // ===== RED / BLACK BUTTON STYLE =====
    // ================= MENU OPEN / CLOSE ANIMATION =================
    private void openMenu() {
        if (iconRing != null) iconRing.stop();
        mCollapsed.setVisibility(View.GONE);
        mExpanded.animate().cancel();
        mExpanded.setVisibility(View.VISIBLE);
        mExpanded.setPivotX(0f);
        mExpanded.setPivotY(0f);
        mExpanded.setAlpha(0f);
        mExpanded.setScaleX(0.55f);
        mExpanded.setScaleY(0.55f);
        mExpanded.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(320)
                .setInterpolator(new OvershootInterpolator(1.15f)).start();
        if (vipBg != null) vipBg.start();
        staggerIn(curTab >= 0 && curTab < pages.size() ? pages.get(curTab) : mods);
        staggerIn(sidebar, -dp(30));
    }

    private void closeMenu() {
        mExpanded.animate().cancel();
        mExpanded.setPivotX(0f);
        mExpanded.setPivotY(0f);
        mExpanded.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(200)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        mExpanded.setVisibility(View.GONE);
                        mExpanded.setAlpha(1f);
                        mExpanded.setScaleX(1f);
                        mExpanded.setScaleY(1f);
                        if (vipBg != null) vipBg.stop();
                        mCollapsed.setVisibility(View.VISIBLE);
                        mCollapsed.setAlpha(ICON_ALPHA);
                        if (iconRing != null) iconRing.start();
                    }
                }).start();
    }

    // Features ek ek karke side se slide-in hote hain
    private void staggerIn(LinearLayout list) {
        if (list == null) return;
        int n = Math.min(list.getChildCount(), 16);
        for (int i = 0; i < n; i++) {
            View v = list.getChildAt(i);
            v.animate().cancel();
            v.setAlpha(0f);
            v.setTranslationX(dp(36));
            v.animate().alpha(1f).translationX(0f).setStartDelay(120L + i * 45L).setDuration(300).start();
        }
    }

    // ================= ANIMATED BACKGROUND DRAWABLE =================
    // Rotating neon sweep border + halo, drifting glow blob, twinkling floating sparkles.
    static class VipBgDrawable extends Drawable {
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint blobP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint haloP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path clip = new Path();
        private final Matrix mtx = new Matrix();
        private final float radius, stroke;
        private final int topC, bottomC;
        private final int[] ring;
        private final int count;
        private final boolean blobOn;
        private final float[] px, py, ps, pv, pph;
        private SweepGradient sweep;
        private RadialGradient blob, blob2;
        private final Paint blobP2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float angle, time, cx, cy;
        private long last;
        private ValueAnimator anim;

        VipBgDrawable(float radius, float stroke, int topC, int bottomC, int[] ring, int particles, boolean blobOn) {
            this.radius = radius;
            this.stroke = stroke;
            this.topC = topC;
            this.bottomC = bottomC;
            this.ring = ring;
            this.count = particles;
            this.blobOn = blobOn;
            px = new float[particles];
            py = new float[particles];
            ps = new float[particles];
            pv = new float[particles];
            pph = new float[particles];
            Random r = new Random(7);
            for (int i = 0; i < particles; i++) {
                px[i] = r.nextFloat();
                py[i] = r.nextFloat();
                ps[i] = 1.2f + r.nextFloat() * 2.2f;
                pv[i] = 0.02f + r.nextFloat() * 0.05f;
                pph[i] = r.nextFloat() * 6.28f;
            }
            borderP.setStyle(Paint.Style.STROKE);
            borderP.setStrokeWidth(stroke);
            haloP.setStyle(Paint.Style.STROKE);
            haloP.setStrokeWidth(stroke * 2.8f);
            dotP.setColor(ring[0]);
        }

        @Override
        protected void onBoundsChange(android.graphics.Rect b) {
            super.onBoundsChange(b);
            if (b.isEmpty()) return;
            fillP.setShader(new LinearGradient(0, b.top, 0, b.bottom, topC, bottomC, Shader.TileMode.CLAMP));
            cx = b.exactCenterX();
            cy = b.exactCenterY();
            int[] sc = new int[ring.length + 1];
            System.arraycopy(ring, 0, sc, 0, ring.length);
            sc[ring.length] = ring[0];
            sweep = new SweepGradient(cx, cy, sc, null);
            int glow = (ring[0] & 0x00FFFFFF) | 0x66000000;
            blob = new RadialGradient(0, 0, Math.max(b.width(), b.height()) * 0.6f,
                    glow, glow & 0x00FFFFFF, Shader.TileMode.CLAMP);
            int glow2 = (ring[ring.length > 1 ? 1 : 0] & 0x00FFFFFF) | 0x55000000;
            blob2 = new RadialGradient(0, 0, Math.max(b.width(), b.height()) * 0.55f,
                    glow2, glow2 & 0x00FFFFFF, Shader.TileMode.CLAMP);
            rect.set(b.left + stroke / 2f, b.top + stroke / 2f, b.right - stroke / 2f, b.bottom - stroke / 2f);
            clip.reset();
            clip.addRoundRect(rect, radius, radius, Path.Direction.CW);
        }

        @Override
        public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            if (b.isEmpty() || sweep == null) return;
            float w = b.width(), h = b.height();

            c.drawRoundRect(rect, radius, radius, fillP);

            c.save();
            c.clipPath(clip);
            if (blobOn && blob != null) {
                float bx = w * (0.5f + 0.38f * (float) Math.sin(time * 0.7f));
                float by = h * (0.5f + 0.38f * (float) Math.cos(time * 0.5f));
                mtx.setTranslate(b.left + bx, b.top + by);
                blob.setLocalMatrix(mtx);
                blobP.setShader(blob);
                c.drawRect(b, blobP);
                if (blob2 != null) {
                    float bx2 = w * (0.5f + 0.40f * (float) Math.sin(time * 0.45f + 2f));
                    float by2 = h * (0.5f + 0.40f * (float) Math.cos(time * 0.6f + 1f));
                    Matrix m2 = new Matrix();
                    m2.setTranslate(b.left + bx2, b.top + by2);
                    blob2.setLocalMatrix(m2);
                    blobP2.setShader(blob2);
                    c.drawRect(b, blobP2);
                }
            }
            for (int i = 0; i < count; i++) {
                float a = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(time * 2f + pph[i]));
                dotP.setAlpha((int) (a * 170));
                c.drawCircle(b.left + px[i] * w, b.top + py[i] * h, ps[i], dotP);
            }
            c.restore();

            mtx.setRotate(angle, cx, cy);
            sweep.setLocalMatrix(mtx);
            haloP.setShader(sweep);
            haloP.setAlpha(55);
            c.drawRoundRect(rect, radius, radius, haloP);
            borderP.setShader(sweep);
            c.drawRoundRect(rect, radius, radius, borderP);
        }

        private void step(float dt) {
            angle = (angle + dt * 70f) % 360f;
            time += dt;
            for (int i = 0; i < count; i++) {
                py[i] -= pv[i] * dt;
                if (py[i] < -0.05f) {
                    py[i] = 1.05f;
                    px[i] = (px[i] + 0.37f) % 1f;
                }
            }
        }

        void start() {
            if (anim != null && anim.isRunning()) return;
            last = System.nanoTime();
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(1000);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    long now = System.nanoTime();
                    float dt = (now - last) / 1000000000f;
                    last = now;
                    if (dt > 0.1f) dt = 0.1f;
                    step(dt);
                    invalidateSelf();
                }
            });
            anim.start();
        }

        void stop() {
            if (anim != null) {
                anim.cancel();
                anim = null;
            }
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    // (naam wahi rakha taaki baaki code na badle) - ab dark panel + gold border
    private GradientDrawable redBlackButtonBackground(int fillColor) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#1A2540"), fillColor});
        drawable.setCornerRadius(dp(14));
        drawable.setStroke(dp(1), GOLD);
        return drawable;
    }

    // ON/OFF buttons: rounded, rang ke saath
    private GradientDrawable vipBtn(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(14));
        d.setStroke(dp(1), GOLD);
        return d;
    }

    // Header ke neeche patli gold line
    private View goldDivider() {
        View v = new View(getContext);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, dp(2));
        lp.setMargins(dp(14), 0, dp(14), dp(4));
        v.setLayoutParams(lp);
        v.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.TRANSPARENT, GOLD, Color.TRANSPARENT}));
        return v;
    }

    // Category / Collapse header ka background
    private GradientDrawable categoryBg() {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#14141F"), CategoryBG, Color.parseColor("#14141F")});
        d.setCornerRadius(dp(10));
        d.setStroke(dp(1), GOLD_DARK);
        return d;
    }

    private void Button(LinearLayout linLayout, final int featNum, final String featName) {
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
        layoutParams.setMargins(7, 7, 7, 7);
        button.setLayoutParams(layoutParams);
        button.setTextColor(TEXT_COLOR_2);
        button.setAllCaps(false); //Disable caps to support html
        button.setText(Html.fromHtml(featName));
        button.setBackground(redBlackButtonBackground(BTN_COLOR));
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                switch (featNum) {

                    case -6:
                        selectTab(0);
                        break;
                    case -100:
                        stopChecking = true;
                        break;
                }
                Preferences.changeFeatureInt(featName, featNum, 0);
            }
        });

        linLayout.addView(button);
    }

    private void ButtonLink(LinearLayout linLayout, final String featName, final String url) {
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
        layoutParams.setMargins(7, 7, 7, 7);
        button.setLayoutParams(layoutParams);
        button.setAllCaps(false); //Disable caps to support html
        button.setTextColor(TEXT_COLOR_2);
        button.setText(Html.fromHtml(featName));
        button.setBackground(redBlackButtonBackground(BTN_COLOR));
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.setData(Uri.parse(url));
                getContext.startActivity(intent);
            }
        });
        linLayout.addView(button);
    }

    private void ButtonOnOff(LinearLayout linLayout, final int featNum, String featName, boolean switchedOn) {
        final Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
        layoutParams.setMargins(7, 7, 7, 7);
        button.setLayoutParams(layoutParams);
        button.setTextColor(TEXT_COLOR_2);
        button.setAllCaps(false); //Disable caps to support html

        final String finalfeatName = featName.replace("OnOff_", "");
        boolean isOn = Preferences.loadPrefBool(featName, featNum, switchedOn);
        if (isOn) {
            button.setText(Html.fromHtml(finalfeatName + ": ON"));
            button.setBackground(vipBtn(BtnON));
            isOn = false;
        } else {
            button.setText(Html.fromHtml(finalfeatName + ": OFF"));
            button.setBackground(vipBtn(BtnOFF));
            isOn = true;
        }
        final boolean finalIsOn = isOn;
        button.setOnClickListener(new View.OnClickListener() {
            boolean isOn = finalIsOn;

            public void onClick(View v) {
                Preferences.changeFeatureBool(finalfeatName, featNum, isOn);
                //Log.d(TAG, finalfeatName + " " + featNum + " " + isActive2);
                if (isOn) {
                    button.setText(Html.fromHtml(finalfeatName + ": ON"));
                    button.setBackground(vipBtn(BtnON));
                    isOn = false;
                } else {
                    button.setText(Html.fromHtml(finalfeatName + ": OFF"));
                    button.setBackground(vipBtn(BtnOFF));
                    isOn = true;
                }
            }
        });
        linLayout.addView(button);
    }

    private void Spinner(LinearLayout linLayout, final int featNum, final String featName, final String list) {
        Log.d(TAG, "spinner " + featNum + " " + featName + " " + list);
        final List<String> lists = new LinkedList<>(Arrays.asList(list.split(",")));

        // Create another LinearLayout as a workaround to use it as a background
        // to keep the down arrow symbol. No arrow symbol if setBackgroundColor set
        LinearLayout linearLayout2 = new LinearLayout(getContext);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParams2.setMargins(7, 2, 7, 2);
        linearLayout2.setOrientation(LinearLayout.VERTICAL);
        linearLayout2.setBackground(redBlackButtonBackground(BTN_COLOR));
        linearLayout2.setLayoutParams(layoutParams2);

        final Spinner spinner = new Spinner(getContext, Spinner.MODE_DROPDOWN);
        spinner.setLayoutParams(layoutParams2);
        spinner.getBackground().setColorFilter(1, PorterDuff.Mode.SRC_ATOP); //trick to show white down arrow color
        //Creating the ArrayAdapter instance having the list
        ArrayAdapter aa = new ArrayAdapter(getContext, android.R.layout.simple_spinner_dropdown_item, lists);
        aa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        //Setting the ArrayAdapter data on the Spinner'
        spinner.setAdapter(aa);
        spinner.setSelection(Preferences.loadPrefInt(featName, featNum));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
                Preferences.changeFeatureInt(spinner.getSelectedItem().toString(), featNum, position);
                ((TextView) parentView.getChildAt(0)).setTextColor(TEXT_COLOR_2);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        linearLayout2.addView(spinner);
        linLayout.addView(linearLayout2);
    }

    private void InputNum(LinearLayout linLayout, final int featNum, final String featName, final int maxValue) {
        LinearLayout linearLayout = new LinearLayout(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
        layoutParams.setMargins(7, 7, 7, 7);

        final Button button = new Button(getContext);
        int num = Preferences.loadPrefInt(featName, featNum);
        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + ((num == 0) ? 1 : num) + "</font>"));
        button.setAllCaps(false);
        button.setLayoutParams(layoutParams);
        button.setBackground(redBlackButtonBackground(BTN_COLOR));
        button.setTextColor(TEXT_COLOR_2);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AlertDialog.Builder alertName = new AlertDialog.Builder(getContext);
                final EditText editText = new EditText(getContext);
                if (maxValue != 0)
                    editText.setHint("Max value: " + maxValue);
                editText.setInputType(InputType.TYPE_CLASS_NUMBER);
                editText.setKeyListener(DigitsKeyListener.getInstance("0123456789-"));
                InputFilter[] FilterArray = new InputFilter[1];
                FilterArray[0] = new InputFilter.LengthFilter(10);
                editText.setFilters(FilterArray);
                editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(View v, boolean hasFocus) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(getContext.INPUT_METHOD_SERVICE);
                        if (hasFocus) {
                            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
                        } else {
                            imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                        }
                    }
                });
                editText.requestFocus();

                alertName.setTitle("Input number");
                alertName.setView(editText);
                LinearLayout layoutName = new LinearLayout(getContext);
                layoutName.setOrientation(LinearLayout.VERTICAL);
                layoutName.addView(editText); // displays the user input bar
                alertName.setView(layoutName);

                alertName.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        int num;
                        try {
                            num = Integer.parseInt(TextUtils.isEmpty(editText.getText().toString()) ? "0" : editText.getText().toString());
                            if (maxValue != 0 && num >= maxValue)
                                num = maxValue;
                        } catch (NumberFormatException ex) {
                            if (maxValue != 0)
                                num = maxValue;
                            else
                                num = 2147483640;
                        }

                        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + num + "</font>"));
                        Preferences.changeFeatureInt(featName, featNum, num);

                        editText.setFocusable(false);
                    }
                });

                alertName.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        // dialog.cancel(); // closes dialog
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(getContext.INPUT_METHOD_SERVICE);
                        imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                    }
                });

                if (overlayRequired) {
                    AlertDialog dialog = alertName.create(); // display the dialog
                    dialog.getWindow().setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
                    dialog.show();
                } else {
                    alertName.show();
                }
            }
        });

        linearLayout.addView(button);
        linLayout.addView(linearLayout);
    }

    private void InputText(LinearLayout linLayout, final int featNum, final String featName) {
        LinearLayout linearLayout = new LinearLayout(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
        layoutParams.setMargins(7, 7, 7, 7);

        final Button button = new Button(getContext);

        String string = Preferences.loadPrefString(featName, featNum);
        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + string + "</font>"));

        button.setAllCaps(false);
        button.setLayoutParams(layoutParams);
        button.setBackground(redBlackButtonBackground(BTN_COLOR));
        button.setTextColor(TEXT_COLOR_2);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AlertDialog.Builder alertName = new AlertDialog.Builder(getContext);

                final EditText editText = new EditText(getContext);
                editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(View v, boolean hasFocus) {
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(getContext.INPUT_METHOD_SERVICE);
                        if (hasFocus) {
                            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
                        } else {
                            imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                        }
                    }
                });
                editText.requestFocus();

                alertName.setTitle("Input text");
                alertName.setView(editText);
                LinearLayout layoutName = new LinearLayout(getContext);
                layoutName.setOrientation(LinearLayout.VERTICAL);
                layoutName.addView(editText); // displays the user input bar
                alertName.setView(layoutName);

                alertName.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        String str = editText.getText().toString();
                        button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + str + "</font>"));
                        Preferences.changeFeatureString(featName, featNum, str);
                        editText.setFocusable(false);
                    }
                });

                alertName.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        //dialog.cancel(); // closes dialog
                        InputMethodManager imm = (InputMethodManager) getContext.getSystemService(getContext.INPUT_METHOD_SERVICE);
                        imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                    }
                });


                if (overlayRequired) {
                    AlertDialog dialog = alertName.create(); // display the dialog
                    dialog.getWindow().setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
                    dialog.show();
                } else {
                    alertName.show();
                }
            }
        });

        linearLayout.addView(button);
        linLayout.addView(linearLayout);
    }

    private void CheckBox(LinearLayout linLayout, final int featNum, final String featName, boolean switchedOn) {
        final CheckBox checkBox = new CheckBox(getContext);
        checkBox.setText(featName);
        checkBox.setTextColor(TEXT_COLOR_2);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
            checkBox.setButtonTintList(ColorStateList.valueOf(CheckBoxColor));
        checkBox.setChecked(Preferences.loadPrefBool(featName, featNum, switchedOn));
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (checkBox.isChecked()) {
                    Preferences.changeFeatureBool(featName, featNum, isChecked);
                } else {
                    Preferences.changeFeatureBool(featName, featNum, isChecked);
                }
            }
        });
        linLayout.addView(checkBox);
    }

    private void RadioButton(LinearLayout linLayout, final int featNum, String featName, final String list) {
        //Credit: LoraZalora
        final List<String> lists = new LinkedList<>(Arrays.asList(list.split(",")));

        final TextView textView = new TextView(getContext);
        textView.setText(featName + ":");
        textView.setTextColor(TEXT_COLOR_2);

        final RadioGroup radioGroup = new RadioGroup(getContext);
        radioGroup.setPadding(10, 5, 10, 5);
        radioGroup.setOrientation(LinearLayout.VERTICAL);
        radioGroup.addView(textView);

        for (int i = 0; i < lists.size(); i++) {
            final RadioButton Radioo = new RadioButton(getContext);
            final String finalfeatName = featName, radioName = lists.get(i);
            View.OnClickListener first_radio_listener = new View.OnClickListener() {
                public void onClick(View v) {
                    textView.setText(Html.fromHtml(finalfeatName + ": <font color='" + NumberTxtColor + "'>" + radioName));
                    Preferences.changeFeatureInt(finalfeatName, featNum, radioGroup.indexOfChild(Radioo));
                }
            };
            System.out.println(lists.get(i));
            Radioo.setText(lists.get(i));
            Radioo.setTextColor(Color.LTGRAY);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
                Radioo.setButtonTintList(ColorStateList.valueOf(RadioColor));
            Radioo.setOnClickListener(first_radio_listener);
            radioGroup.addView(Radioo);
        }

        int index = Preferences.loadPrefInt(featName, featNum);
        if (index > 0) { //Preventing it to get an index less than 1. below 1 = null = crash
            textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + lists.get(index - 1)));
            ((RadioButton) radioGroup.getChildAt(index)).setChecked(true);
        }
        linLayout.addView(radioGroup);
    }

    private void Collapse(LinearLayout linLayout, final String text, final boolean expanded) {
        LinearLayout.LayoutParams layoutParamsLL = new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
        layoutParamsLL.setMargins(0, 5, 0, 0);

        LinearLayout collapse = new LinearLayout(getContext);
        collapse.setLayoutParams(layoutParamsLL);
        collapse.setVerticalGravity(16);
        collapse.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout collapseSub = new LinearLayout(getContext);
        collapseSub.setVerticalGravity(16);
        collapseSub.setPadding(0, 5, 0, 5);
        collapseSub.setOrientation(LinearLayout.VERTICAL);
        collapseSub.setBackgroundColor(Color.parseColor("#12121E"));
        collapseSub.setVisibility(View.GONE);
        mCollapse = collapseSub;

        final TextView textView = new TextView(getContext);
        textView.setBackground(categoryBg());
        textView.setText("▽ " + text + " ▽");
        textView.setGravity(Gravity.CENTER);
        textView.setTextColor(GOLD);
        textView.setTypeface(null, Typeface.BOLD);
        textView.setPadding(0, 20, 0, 20);

        if (expanded) {
            collapseSub.setVisibility(View.VISIBLE);
            textView.setText("△ " + text + " △");
        }

        textView.setOnClickListener(new View.OnClickListener() {
            boolean isChecked = expanded;

            @Override
            public void onClick(View v) {

                boolean z = !isChecked;
                isChecked = z;
                if (z) {
                    collapseSub.setVisibility(View.VISIBLE);
                    textView.setText("△ " + text + " △");
                    return;
                }
                collapseSub.setVisibility(View.GONE);
                textView.setText("▽ " + text + " ▽");
            }
        });
        collapse.addView(textView);
        collapse.addView(collapseSub);
        linLayout.addView(collapse);
    }

    private void Category(LinearLayout linLayout, String text) {
        TextView textView = new TextView(getContext);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        lp.setMargins(dp(8), dp(8), dp(8), dp(4));
        textView.setLayoutParams(lp);
        textView.setBackground(categoryBg());
        textView.setText(Html.fromHtml(text));
        textView.setGravity(Gravity.CENTER);
        textView.setTextColor(GOLD);
        textView.setTypeface(null, Typeface.BOLD);
        textView.setLetterSpacing(0.06f);
        textView.setPadding(0, dp(6), 0, dp(6));
        linLayout.addView(textView);
    }

    private void TextView(LinearLayout linLayout, String text) {
        TextView textView = new TextView(getContext);
        textView.setText(Html.fromHtml(text));
        textView.setTextColor(TEXT_COLOR_2);
        textView.setPadding(10, 5, 10, 5);
        linLayout.addView(textView);
    }

    private void WebTextView(LinearLayout linLayout, String text) {
        WebView wView = new WebView(getContext);
        wView.loadData(text, "text/html", "utf-8");
        wView.setBackgroundColor(0x00000000); //Transparent
        wView.setPadding(0, 5, 0, 5);
   //     wView.getSettings().setAppCacheEnabled(false);
        linLayout.addView(wView);
    }

    private boolean isViewCollapsed() {
        return rootFrame == null || mCollapsed.getVisibility() == View.VISIBLE;
    }

    //For our image a little converter
    private int convertDipToPixels(int i) {
        return (int) ((((float) i) * getContext.getResources().getDisplayMetrics().density) + 0.5f);
    }

    private int dp(int i) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, (float) i, getContext.getResources().getDisplayMetrics());
    }

    public void setVisibility(int view) {
        if (rootFrame != null) {
            rootFrame.setVisibility(view);
        }
    }

    public void onDestroy() {
        if (vipBg != null) vipBg.stop();
        if (iconRing != null) iconRing.stop();
        if (shimmer != null) shimmer.cancel();
        if (iconPulse != null) iconPulse.cancel();
        if (rootFrame != null) {
            mWindowManager.removeView(rootFrame);
        }
    }
}
