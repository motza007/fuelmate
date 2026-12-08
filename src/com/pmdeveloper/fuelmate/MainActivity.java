package com.pmdeveloper.fuelmate;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PRIVACY_URL = "https://gist.github.com/motza007";

    private SatinTheme theme;
    private ProEntitlementManager billing;
    private AdMobRewardedManager admob;
    private boolean thai;

    private FuelViews.AuroraView aurora;
    private FuelViews.ServiceProgressBar oilBar;
    private TextView kmlBigTv, subMetricsTv, oilStatusTv, logListTv, badgeTv, footerTv;
    private EditText etOdo, etAmt, etCost;
    private Button btnPetrol, btnEv;
    private boolean evMode = false;
    private double lastOilOdo = 40000.0;
    private final double oilIntervalKm = 10000.0;
    private final List<FuelCore.FillEntry> entries = new ArrayList<>();
    private Dialog unlockDialog;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) getWindow().setDecorFitsSystemWindows(false);
        thai = AppLang.isThai(this);
        theme = new SatinTheme(AppLang.isDark(this));
        // Seed initial sample baseline so chart & km/L work smoothly out-of-the-box
        entries.add(new FuelCore.FillEntry(42000, 34.0, 1220, false, "01/12"));
        entries.add(new FuelCore.FillEntry(42540, 33.8, 1210, false, "05/12"));

        admob = new AdMobRewardedManager(this);
        admob.initAndRequestConsent(this);
        billing = new ProEntitlementManager(this, (pro, price, msg) -> runOnUiThread(() -> {
            if (pro) dismissUnlockDialog();
            if (msg != null && !msg.isEmpty()) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshHeader();
        }));
        buildUi();
        setFuelType(false);
        refreshStats();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        aurora = new FuelViews.AuroraView(this, theme);
        root.addView(aurora, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        int p = dp(14);
        wrap.setPadding(p, dp(36), p, dp(22));
        root.addView(wrap, new FrameLayout.LayoutParams(-1, -1));

        // Top Bar
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        top.addView(logo, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(10), 0, 0, 0);
        TextView titleTv = new TextView(this);
        titleTv.setText("FuelMate");
        titleTv.setTextColor(theme.ink); titleTv.setTextSize(19f);
        titleTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        badgeTv = new TextView(this);
        badgeTv.setTextColor(theme.muted); badgeTv.setTextSize(11.5f);
        titles.addView(titleTv); titles.addView(badgeTv);
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));

        ImageButton menuBtn = new ImageButton(this);
        menuBtn.setImageResource(R.drawable.ic_menu);
        menuBtn.setColorFilter(theme.ink);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        menuBtn.setMinimumWidth(dp(48)); menuBtn.setMinimumHeight(dp(48));
        menuBtn.setOnClickListener(v -> showMenuSheet());
        top.addView(menuBtn, new LinearLayout.LayoutParams(dp(48), dp(48)));
        wrap.addView(top);

        // Mode Pills (Petrol vs EV)
        LinearLayout modes = new LinearLayout(this);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        btnPetrol = new Button(this); btnPetrol.setAllCaps(false); btnPetrol.setText(t("น้ำมัน / ไฮบริด (km/L)", "Petrol / Hybrid (km/L)"));
        btnEv = new Button(this); btnEv.setAllCaps(false); btnEv.setText(t("รถยนต์ไฟฟ้า EV (kWh)", "EV Charge (km/kWh)"));
        btnPetrol.setOnClickListener(v -> setFuelType(false));
        btnEv.setOnClickListener(v -> setFuelType(true));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, dp(42), 1f); mp.setMargins(dp(3), dp(8), dp(3), dp(4));
        modes.addView(btnPetrol, mp); modes.addView(btnEv, new LinearLayout.LayoutParams(mp));
        wrap.addView(modes);

        // Hero Efficiency + Service Progress Card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(theme.cardDrawable(this, 20f));
        hero.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(-1, -2); hLp.topMargin = dp(6);
        wrap.addView(hero, hLp);

        kmlBigTv = new TextView(this);
        kmlBigTv.setTextColor(theme.accentStart); kmlBigTv.setTextSize(30f);
        kmlBigTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        kmlBigTv.setGravity(Gravity.CENTER);
        hero.addView(kmlBigTv);

        subMetricsTv = new TextView(this);
        subMetricsTv.setTextColor(theme.muted); subMetricsTv.setTextSize(12.5f); subMetricsTv.setGravity(Gravity.CENTER);
        hero.addView(subMetricsTv);

        oilStatusTv = new TextView(this);
        oilStatusTv.setTextColor(theme.ink); oilStatusTv.setTextSize(12f);
        oilStatusTv.setPadding(0, dp(10), 0, dp(4));
        hero.addView(oilStatusTv);

        oilBar = new FuelViews.ServiceProgressBar(this, theme);
        hero.addView(oilBar, new LinearLayout.LayoutParams(-1, dp(10)));

        // Fill-Up Quick Input Card
        LinearLayout formCard = new LinearLayout(this);
        formCard.setOrientation(LinearLayout.VERTICAL);
        formCard.setBackground(theme.cardDrawable(this, 20f));
        formCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(-1, 0, 1f); fLp.topMargin = dp(8);
        wrap.addView(formCard, fLp);

        etOdo = makeNumInput("43080");
        etAmt = makeNumInput("33.5");
        etCost = makeNumInput("1205");
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, -2, 1f); ep.setMargins(dp(3), dp(2), dp(3), dp(2));
        row.addView(labeled(t("เลขไมล์ (km)", "Odometer"), etOdo), ep);
        row.addView(labeled(t("ลิตร / kWh", "Liters / kWh"), etAmt), new LinearLayout.LayoutParams(ep));
        row.addView(labeled(t("ยอดเงิน (฿)", "Cost"), etCost), new LinearLayout.LayoutParams(ep));
        formCard.addView(row);

        logListTv = new TextView(this);
        logListTv.setTextColor(theme.ink); logListTv.setTextSize(12f); logListTv.setLineSpacing(0f, 1.3f);
        logListTv.setPadding(dp(4), dp(10), dp(4), dp(4));
        formCard.addView(logListTv);

        // Action Bar
        LinearLayout btns = new LinearLayout(this); btns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-1, -2); bLp.topMargin = dp(8);

        LinearLayout logBtn = theme.buildSatinButton(this, R.drawable.ic_plus, t("+ บันทึกเติม", "+ Log Fill-Up"), true);
        logBtn.setOnClickListener(v -> addFillUp());
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, dp(48), 1.15f); lp1.rightMargin = dp(6);
        btns.addView(logBtn, lp1);

        LinearLayout oilBtn = theme.buildSatinButton(this, R.drawable.ic_undo, t("รีเซ็ตน้ำมันเครื่อง", "Oil Reset"), false);
        oilBtn.setOnClickListener(v -> {
            if (!entries.isEmpty()) lastOilOdo = entries.get(entries.size() - 1).odoKm;
            refreshStats();
            Toast.makeText(this, t("รีเซ็ตระยะเปลี่ยนน้ำมันเครื่องแล้ว", "Oil interval reset"), Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, dp(48), 1f); lp2.rightMargin = dp(6);
        btns.addView(oilBtn, lp2);

        LinearLayout xlsBtn = theme.buildSatinButton(this, R.drawable.ic_share, t(".xlsx", "Export"), false);
        xlsBtn.setOnClickListener(v -> exportXlsx());
        btns.addView(xlsBtn, new LinearLayout.LayoutParams(0, dp(48), 0.75f));
        wrap.addView(btns, bLp);

        footerTv = new TextView(this);
        footerTv.setTextColor(theme.muted); footerTv.setTextSize(11.5f); footerTv.setGravity(Gravity.CENTER);
        footerTv.setPadding(0, dp(6), 0, 0);
        wrap.addView(footerTv);

        setContentView(root);
        refreshHeader();
    }

    private LinearLayout labeled(String title, EditText et) {
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        TextView tv = new TextView(this); tv.setText(title); tv.setTextColor(theme.muted); tv.setTextSize(11.5f);
        col.addView(tv);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.topMargin = dp(4);
        col.addView(et, elp);
        return col;
    }

    private EditText makeNumInput(String def) {
        EditText et = new EditText(this);
        et.setText(def);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setTextColor(theme.ink); et.setTextSize(13.5f); et.setSingleLine(true);
        et.setBackground(theme.inputBoxDrawable(this));
        et.setPadding(dp(10), dp(9), dp(10), dp(9));
        et.setMinimumHeight(dp(42));
        return et;
    }

    private void setFuelType(boolean ev) {
        this.evMode = ev;
        btnPetrol.setBackground(theme.pillDrawable(this, !ev)); btnPetrol.setTextColor(!ev ? Color.WHITE : theme.ink);
        btnEv.setBackground(theme.pillDrawable(this, ev)); btnEv.setTextColor(ev ? Color.WHITE : theme.ink);
        refreshStats();
    }

    private double parse(EditText et, double fallback) {
        try { return Double.parseDouble(et.getText().toString().trim()); }
        catch (Exception e) { return fallback; }
    }

    private void addFillUp() {
        double odo = parse(etOdo, 0);
        double amt = parse(etAmt, 0);
        double cost = parse(etCost, 0);
        if (odo <= 0 || amt <= 0) { Toast.makeText(this, t("กรอกเลขไมล์และปริมาณให้ถูกต้อง", "Enter valid odometer & volume"), Toast.LENGTH_SHORT).show(); return; }
        String today = new SimpleDateFormat("dd/MM", Locale.US).format(new Date());
        entries.add(new FuelCore.FillEntry(odo, amt, cost, evMode, today));
        etOdo.setText(String.format(Locale.US, "%.0f", odo + 520));
        refreshStats();
    }

    private void refreshStats() {
        FuelCore.Summary sum = FuelCore.compute(entries, lastOilOdo, oilIntervalKm);
        String unit = evMode ? "km/kWh" : t("กม./ลิตร", "km/L");
        String cur = t("฿", "$");
        kmlBigTv.setText(String.format(Locale.US, "%.1f %s", sum.avgEfficiency, unit));
        subMetricsTv.setText(String.format(Locale.US,
            t("เฉลี่ย %s%.2f/กม.  •  ล่าสุด %.1f %s  •  รวม %,.0f กม.",
              "Cost %s%.2f/km  •  Last %.1f %s  •  Total %,.0f km"),
            cur, sum.costPerKm, sum.lastLegEfficiency, unit, sum.totalDistanceKm));
        oilStatusTv.setText(String.format(Locale.US,
            t("เช็กน้ำมันเครื่อง/เช็กระยะ: เหลืออีก %,.0f กม.", "Next Oil / Service Due: in %,.0f km"),
            sum.oilRemainingKm));
        oilBar.setRemaining(sum.oilRemainingKm, oilIntervalKm);

        StringBuilder sb = new StringBuilder();
        int start = Math.max(0, entries.size() - 5);
        for (int i = entries.size() - 1; i >= start; i--) {
            FuelCore.FillEntry e = entries.get(i);
            sb.append(e.dateLabel).append("  •  ").append((int) e.odoKm).append(" km  •  ")
              .append(String.format(Locale.US, "%.1f %s", e.litersOrKwh, e.isEv ? "kWh" : "L"))
              .append("  •  ").append(cur).append((int) e.totalCost).append('\n');
        }
        logListTv.setText(sb.toString().trim());
    }

    private void exportXlsx() {
        if (!billing.hasProAccess()) { showUnlockDialog(); return; }
        try {
            List<List<String>> rows = new ArrayList<>();
            rows.add(Arrays.asList("Date", "Odometer km", "Liters/kWh", "Cost", "Type"));
            for (FuelCore.FillEntry e : entries) {
                rows.add(Arrays.asList(e.dateLabel, String.valueOf((int) e.odoKm),
                    String.format(Locale.US, "%.2f", e.litersOrKwh), String.format(Locale.US, "%.2f", e.totalCost), e.isEv ? "EV" : "Fuel"));
            }
            File out = new File(AppShareProvider.getExportsDir(this), "FuelMate_Log.xlsx");
            OoxmlWriter.writeWorkbook(out, "FuelLog", rows);
            Uri uri = AppShareProvider.buildUri("FuelMate_Log.xlsx");
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, t("ส่งออกประวัติรถ .xlsx", "Export Fuel Log .xlsx")));
        } catch (Exception ex) {
            Toast.makeText(this, ex.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshHeader() {
        boolean pro = billing.hasProAccess();
        String tier = billing.isPro() ? t("Pro ถาวร", "Pro Lifetime") : (pro ? t("ปลดล็อก 24 ชม.", "24h Pass") : t("รุ่นฟรี", "Free"));
        badgeTv.setText(tier + "  •  " + t("คำนวณอัตราสิ้นเปลือง", "Mileage & Cost Log"));
        footerTv.setText(t("แตะ ≡ เพื่อสลับภาษา EN/TH โหมดมืด หรืออัปเกรด Pro", "Tap ≡ Menu for EN/TH, Theme or Pro Export"));
    }

    private void dismissUnlockDialog() { if (unlockDialog != null && unlockDialog.isShowing()) unlockDialog.dismiss(); unlockDialog = null; }

    private void showUnlockDialog() {
        dismissUnlockDialog();
        Dialog d = new Dialog(this); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.cardDrawable(this, 22f)); box.setPadding(dp(20), dp(18), dp(20), dp(18));
        TextView h = new TextView(this); h.setText(t("ปลดล็อกส่งออกประวัติรถ .xlsx", "Unlock Fuel Log .xlsx Export"));
        h.setTextColor(theme.ink); h.setTextSize(17.5f); h.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        TextView sub = new TextView(this); sub.setText(t("ดูโฆษณาเพื่อปลดล็อก 24 ชม. หรืออัปเกรด Pro ถาวร ", "Watch short ad for 24h unlock or lifetime Pro ") + billing.getPriceLabel(thai));
        sub.setTextColor(theme.muted); sub.setTextSize(13f); sub.setPadding(0, dp(8), 0, dp(14));

        LinearLayout adBtn = theme.buildSatinButton(this, R.drawable.ic_play, t("ดูโฆษณา ปลดล็อก 24 ชม.", "Watch Ad • 24h Pass"), true);
        adBtn.setOnClickListener(v -> admob.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
            @Override public void onRewardGranted() { billing.grant24hPass(); runOnUiThread(() -> { dismissUnlockDialog(); refreshHeader(); exportXlsx(); }); }
            @Override public void onAdUnavailable() { runOnUiThread(() -> Toast.makeText(MainActivity.this, t("โฆษณายังไม่พร้อม", "Ad not ready yet"), Toast.LENGTH_SHORT).show()); }
        }));
        LinearLayout proBtn = theme.buildSatinButton(this, R.drawable.ic_crown, t("อัปเกรด Pro ถาวร ", "Upgrade Pro ") + billing.getPriceLabel(thai), false);
        proBtn.setOnClickListener(v -> { dismissUnlockDialog(); billing.launchPurchaseFlow(this, thai); });
        LinearLayout closeBtn = theme.buildSatinButton(this, R.drawable.ic_close, t("ปิด", "Close"), false);
        closeBtn.setOnClickListener(v -> dismissUnlockDialog());
        box.addView(h); box.addView(sub);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48)); lp.bottomMargin = dp(8);
        box.addView(adBtn, lp); box.addView(proBtn, lp); box.addView(closeBtn, new LinearLayout.LayoutParams(-1, dp(48)));
        d.setContentView(box);
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        unlockDialog = d; d.show();
    }

    private void showMenuSheet() {
        Dialog d = new Dialog(this); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.cardDrawable(this, 22f)); box.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout langBtn = theme.buildSatinButton(this, R.drawable.ic_language, t("สลับเป็น English", "Switch to ไทย"), false);
        langBtn.setOnClickListener(v -> { d.dismiss(); AppLang.toggleLang(this); recreate(); });
        LinearLayout darkBtn = theme.buildSatinButton(this, R.drawable.ic_theme_moon, t("สลับโหมด สว่าง / มืด", "Toggle Light / Dark"), false);
        darkBtn.setOnClickListener(v -> { d.dismiss(); AppLang.toggleDark(this); recreate(); });
        LinearLayout proBtn = theme.buildSatinButton(this, R.drawable.ic_crown, t("อัปเกรด FuelMate Pro ", "Upgrade Pro ") + billing.getPriceLabel(thai), true);
        proBtn.setOnClickListener(v -> { d.dismiss(); billing.launchPurchaseFlow(this, thai); });
        LinearLayout restBtn = theme.buildSatinButton(this, R.drawable.ic_check, t("กู้คืนการซื้อ Pro", "Restore Purchase"), false);
        restBtn.setOnClickListener(v -> { d.dismiss(); billing.restorePurchases(true); });
        LinearLayout privBtn = theme.buildSatinButton(this, R.drawable.ic_shield, t("นโยบายความเป็นส่วนตัว", "Privacy Policy"), false);
        privBtn.setOnClickListener(v -> { d.dismiss(); startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48)); lp.bottomMargin = dp(8);
        box.addView(langBtn, lp); box.addView(darkBtn, lp); box.addView(proBtn, lp); box.addView(restBtn, lp);
        box.addView(privBtn, new LinearLayout.LayoutParams(-1, dp(48)));
        d.setContentView(box);
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        d.show();
    }

    private int dp(float v) { return SatinTheme.dp(this, v); }
    private String t(String th, String en) { return AppLang.t(thai, th, en); }
}
