package com.soldier.emu;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity implements InputManager.InputDeviceListener {
    // Juegos de ejemplo hasta que programemos la lectura de archivos .gba
    private final String[] juegos = {"Zelda Minish Cap", "Final Fantasy VI", "Pokemon Esmeralda",
            "Metroid Fusion", "Advance Wars", "Golden Sun", "Mario Kart", "Castlevania",
            "Fire Emblem", "Kirby", "Sonic Advance", "Mega Man Zero"};
    private final int[] colores = {0xFFE0202A, 0xFF7A2BC4, 0xFF1596D1, 0xFFE58A12, 0xFF4FA31E};

    private SharedPreferences prefs;
    private ScrollView scroll;
    private TextView titulo, boton2P, botonPlay;
    private final Map<String, View> secciones = new HashMap<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("soldier", MODE_PRIVATE);
        construir();
        ((InputManager) getSystemService(INPUT_SERVICE)).registerInputDeviceListener(this, null);
    }

    @Override protected void onDestroy() {
        ((InputManager) getSystemService(INPUT_SERVICE)).unregisterInputDeviceListener(this);
        super.onDestroy();
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        construir();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView bola(String texto, int tam, int color, float letra) {
        TextView t = new TextView(this);
        t.setText(texto);
        t.setTextColor(Color.WHITE);
        t.setTextSize(letra);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(4), dp(4), dp(4), dp(4));
        t.setShadowLayer(4, 0, 2, 0xAA000000);
        t.setBackground(new Burbuja(color));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(tam), dp(tam)));
        return t;
    }

    private Set<String> colecciones() {
        return new TreeSet<>(prefs.getStringSet("colecciones", new HashSet<String>()));
    }

    private Set<String> juegosDe(String c) {
        return new HashSet<>(prefs.getStringSet("col_" + c, new HashSet<String>()));
    }

    private void construir() {
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackground(new Olas());
        raiz.setFitsSystemWindows(true);

        scroll = new ScrollView(this);
        final LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(dp(8), dp(130), dp(76), dp(80));
        scroll.addView(lista);
        raiz.addView(scroll);

        secciones.clear();
        agregarSeccion(lista, "Todos", Arrays.asList(juegos));
        for (String c : colecciones()) {
            List<String> l = new ArrayList<>();
            for (String j : juegos) if (juegosDe(c).contains(j)) l.add(j);
            agregarSeccion(lista, c, l);
        }

        titulo = new TextView(this);
        titulo.setText("soldier.emu");
        titulo.setTextColor(Color.WHITE);
        titulo.setTextSize(30);
        FrameLayout.LayoutParams pt = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        pt.topMargin = dp(76);
        raiz.addView(titulo, pt);

        // Arriba izquierda: adorno rayado, lupa y PLAY?
        LinearLayout izq = new LinearLayout(this);
        izq.setBaselineAligned(false);
        for (int i = 0; i < 4; i++) {
            View raya = new View(this);
            raya.setBackgroundColor(0x55FFFFFF);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(4), dp(44));
            p.rightMargin = dp(5);
            izq.addView(raya, p);
        }
        TextView lupa = bola("\uD83D\uDD0D", 48, 0xFF2B55B8, 18);
        lupa.setContentDescription("Buscar");
        lupa.setOnClickListener(v -> buscar());
        izq.addView(lupa);
        botonPlay = bola("PLAY?", 48, 0xFF2B55B8, 11);
        botonPlay.setSingleLine();
        botonPlay.setPadding(0, 0, 0, 0);
        botonPlay.setAlpha(prefs.contains("ultimo") ? 1f : 0.4f);
        botonPlay.setOnClickListener(v -> {
            String u = prefs.getString("ultimo", null);
            if (u != null) abrir(u); else aviso("Todavía no has jugado a nada");
        });
        izq.addView(botonPlay);
        FrameLayout.LayoutParams pi = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        pi.setMargins(dp(12), dp(12), 0, 0);
        raiz.addView(izq, pi);

        boton2P = bola("\uD83C\uDFAE\n2P", 56, 0xFF2B55B8, 12);
        boton2P.setOnClickListener(v -> aviso(hayMando()
                ? "Mando conectado. La configuración llegará en la siguiente fase"
                : "Conecta un mando por Bluetooth u OTG"));
        FrameLayout.LayoutParams p2 = new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.TOP | Gravity.RIGHT);
        p2.setMargins(0, dp(10), dp(10), 0);
        raiz.addView(boton2P, p2);

        // Columna derecha de colecciones
        ScrollView barra = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        barra.addView(col);
        for (final String c : colecciones()) {
            TextView t = bola(c, 56, 0xFF1596D1, c.length() > 5 ? 8 : 12);
            t.setOnClickListener(v -> scroll.smoothScrollTo(0, secciones.get(c).getTop() - dp(70)));
            col.addView(t);
        }
        FrameLayout.LayoutParams pb = new FrameLayout.LayoutParams(dp(56), -1, Gravity.RIGHT);
        pb.setMargins(0, dp(80), dp(10), dp(84));
        raiz.addView(barra, pb);

        TextView mas = bola("+", 60, 0xFF1FA37A, 28);
        mas.setOnClickListener(v -> nuevaColeccion());
        raiz.addView(mas, new FrameLayout.LayoutParams(dp(60), dp(60), Gravity.BOTTOM | Gravity.RIGHT));

        TextView opciones = bola("\u2022\n\u2022 \u2022", 56, 0xFF2B55B8, 14);
        opciones.setContentDescription("Opciones");
        opciones.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Opciones")
                .setItems(new String[]{"Ajustes", "Shaders", "RetroAchievements", "Créditos"},
                        (d, i) -> aviso("Disponible en una próxima fase")).show());
        raiz.addView(opciones, new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.BOTTOM | Gravity.LEFT));

        scroll.getViewTreeObserver().addOnScrollChangedListener(
                () -> titulo.setAlpha(Math.max(0f, 1f - scroll.getScrollY() / (float) dp(100))));
        setContentView(raiz);
        actualizar2P();
    }

    private void agregarSeccion(LinearLayout lista, String nombre, List<String> nombres) {
        TextView cab = new TextView(this);
        cab.setText(nombres.isEmpty() ? nombre + ": mantén pulsado un juego para añadirlo" : nombre);
        cab.setTextColor(Color.WHITE);
        cab.setPadding(dp(8), dp(12), 0, dp(4));
        lista.addView(cab);
        secciones.put(nombre, cab);

        // Filas alternas (4, 3, 4...) como en la PS Vita
        int columnas = Math.max(3, (getResources().getConfiguration().screenWidthDp - 92) / 100);
        int i = 0;
        for (int f = 0; i < nombres.size(); f++) {
            LinearLayout fila = new LinearLayout(this);
            fila.setGravity(Gravity.CENTER_HORIZONTAL);
            lista.addView(fila);
            int enFila = f % 2 == 0 ? columnas : columnas - 1;
            for (int k = 0; k < enFila && i < nombres.size(); k++, i++) {
                final String juego = nombres.get(i);
                Random r = new Random(juego.hashCode());
                String siglas = "";
                for (String palabra : juego.split(" ")) siglas += palabra.charAt(0);
                TextView t = bola(siglas, 74 + r.nextInt(14), colores[r.nextInt(colores.length)], 22);
                t.setOnClickListener(v -> abrir(juego));
                t.setOnLongClickListener(v -> { elegirColeccion(juego); return true; });

                TextView nombre = new TextView(this);
                nombre.setText(juego);
                nombre.setTextColor(Color.WHITE);
                nombre.setTextSize(11);
                nombre.setSingleLine();
                nombre.setEllipsize(android.text.TextUtils.TruncateAt.END);
                nombre.setGravity(Gravity.CENTER);
                nombre.setShadowLayer(4, 0, 2, 0xFF001050);

                LinearLayout celda = new LinearLayout(this);
                celda.setOrientation(LinearLayout.VERTICAL);
                celda.setGravity(Gravity.CENTER_HORIZONTAL);
                celda.addView(t);
                celda.addView(nombre, new LinearLayout.LayoutParams(-1, -2));
                fila.addView(celda, new LinearLayout.LayoutParams(dp(100), dp(112)));
            }
        }
    }

    private void abrir(String juego) {
        prefs.edit().putString("ultimo", juego).apply();
        botonPlay.setAlpha(1f);
        aviso(juego + ": la pantalla de juego llegará en la siguiente fase");
    }

    private void aviso(String texto) { Toast.makeText(this, texto, Toast.LENGTH_SHORT).show(); }

    private void buscar() {
        final EditText campo = new EditText(this);
        new AlertDialog.Builder(this).setTitle("Buscar juego").setView(campo)
                .setPositiveButton("Buscar", (d, w) -> {
                    String q = campo.getText().toString().toLowerCase();
                    final List<String> res = new ArrayList<>();
                    for (String j : juegos) if (j.toLowerCase().contains(q)) res.add(j);
                    if (res.isEmpty()) aviso("No hay juegos con ese nombre");
                    else new AlertDialog.Builder(this).setTitle("Resultados")
                            .setItems(res.toArray(new String[0]), (x, i) -> abrir(res.get(i))).show();
                }).show();
    }

    private void nuevaColeccion() {
        final EditText campo = new EditText(this);
        campo.setSingleLine();
        campo.setHint("Máximo 10 caracteres");
        campo.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});
        new AlertDialog.Builder(this).setTitle("Nueva biblioteca").setView(campo)
                .setPositiveButton("Crear", (d, w) -> {
                    String n = campo.getText().toString().trim();
                    if (n.isEmpty() || n.equals("Todos")) { aviso("Elige otro nombre"); return; }
                    Set<String> s = colecciones();
                    s.add(n);
                    prefs.edit().putStringSet("colecciones", new HashSet<>(s)).apply();
                    construir();
                }).setNegativeButton("Cancelar", null).show();
    }

    private void elegirColeccion(final String juego) {
        final String[] c = colecciones().toArray(new String[0]);
        if (c.length == 0) { aviso("Primero crea una biblioteca con +"); return; }
        new AlertDialog.Builder(this).setTitle("Añadir a").setItems(c, (d, i) -> {
            Set<String> s = juegosDe(c[i]);
            s.add(juego);
            prefs.edit().putStringSet("col_" + c[i], s).apply();
            construir();
        }).show();
    }

    private boolean hayMando() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d != null && !d.isVirtual()
                    && (d.getSources() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD)
                return true;
        }
        return false;
    }

    private void actualizar2P() {
        boolean si = hayMando();
        boton2P.setBackground(new Burbuja(si ? 0xFF1FD36B : 0xFF2B55B8));
    }

    @Override public void onInputDeviceAdded(int id) { actualizar2P(); }
    @Override public void onInputDeviceRemoved(int id) { actualizar2P(); }
    @Override public void onInputDeviceChanged(int id) { actualizar2P(); }

    // Burbuja brillante: esfera, borde y reflejo
    private static class Burbuja extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;
        Burbuja(int color) { this.color = color; }

        private int mezcla(int c, int con, float t) {
            return Color.rgb((int) (Color.red(c) + (Color.red(con) - Color.red(c)) * t),
                    (int) (Color.green(c) + (Color.green(con) - Color.green(c)) * t),
                    (int) (Color.blue(c) + (Color.blue(con) - Color.blue(c)) * t));
        }

        @Override public void draw(Canvas c) {
            float w = getBounds().width(), x = w / 2, y = getBounds().height() / 2f;
            float r = Math.min(x, y) - w * 0.03f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor(0x44000033);
            c.drawCircle(x, y + w * 0.03f, r, p);
            p.setColor(Color.BLACK);
            p.setShader(new RadialGradient(x, y + r * 0.4f, r * 1.4f,
                    new int[]{mezcla(color, Color.WHITE, 0.35f), color, mezcla(color, Color.BLACK, 0.55f)},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r, p);
            p.setShader(new LinearGradient(0, y - r, 0, y, 0xEEFFFFFF, 0x11FFFFFF, Shader.TileMode.CLAMP));
            c.drawOval(new RectF(x - r * 0.68f, y - r * 0.92f, x + r * 0.68f, y - r * 0.12f), p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w * 0.025f);
            p.setColor(0xAAFFFFFF);
            c.drawCircle(x, y, r, p);
        }

        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // Fondo azul con olas
    private static class Olas extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        @Override public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height();
            p.setColor(Color.BLACK);
            p.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0xFF06146B, 0xFF1557E0, 0xFF8FD8FF}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            p.setColor(0x33FFFFFF);
            for (float base : new float[]{0.68f, 0.78f}) {
                Path ola = new Path();
                ola.moveTo(0, h * base);
                ola.cubicTo(w * 0.3f, h * (base - 0.18f), w * 0.65f, h * (base + 0.16f), w, h * (base - 0.08f));
                ola.lineTo(w, h);
                ola.lineTo(0, h);
                c.drawPath(ola, p);
            }
        }

        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
