package com.example.labcalculator;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends AppCompatActivity {

    private TextView txtDisplay;

    private StringBuilder currentInput = new StringBuilder();
    private Double firstValue = null;
    private Character pendingOp = null;
    private boolean lastPressedEquals = false;

    private static final int MAX_LEN = 20;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtDisplay = findViewById(R.id.txtDisplay);

        if (savedInstanceState != null) {
            currentInput = new StringBuilder(savedInstanceState.getString("currentInput", ""));
            if (currentInput.length() == 0) txtDisplay.setText(getString(R.string.zero));
            else txtDisplay.setText(formatDisplay(currentInput.toString()));

            if (savedInstanceState.containsKey("firstValue")) {
                firstValue = savedInstanceState.getDouble("firstValue");
            }
            String op = savedInstanceState.getString("pendingOp");
            pendingOp = (op == null || op.isEmpty()) ? null : op.charAt(0);
            lastPressedEquals = savedInstanceState.getBoolean("lastPressedEquals", false);
        }

        int[] digitIds = new int[] {
                R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
                R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9
        };
        View.OnClickListener digitListener = v -> {
            Button b = (Button) v;
            appendDigit(b.getText().toString());
        };
        for (int id : digitIds) findViewById(id).setOnClickListener(digitListener);

        findViewById(R.id.btnDot).setOnClickListener(v -> appendDot());

        findViewById(R.id.btnAdd).setOnClickListener(v -> setOperator('+'));
        findViewById(R.id.btnSub).setOnClickListener(v -> setOperator('-'));
        findViewById(R.id.btnMul).setOnClickListener(v -> setOperator('*'));
        findViewById(R.id.btnDiv).setOnClickListener(v -> setOperator('/'));

        findViewById(R.id.btnEquals).setOnClickListener(v -> calculateResult());
        findViewById(R.id.btnClear).setOnClickListener(v -> clearAll());
        findViewById(R.id.btnBack).setOnClickListener(v -> backspace());
        findViewById(R.id.btnSign).setOnClickListener(v -> toggleSign());
        findViewById(R.id.btnSqrt).setOnClickListener(v -> applySqrt());

        if (txtDisplay.getText() == null || txtDisplay.getText().length() == 0) {
            txtDisplay.setText(getString(R.string.zero));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("currentInput", currentInput.toString());
        if (firstValue != null) outState.putDouble("firstValue", firstValue);
        outState.putString("pendingOp", pendingOp == null ? null : pendingOp.toString());
        outState.putBoolean("lastPressedEquals", lastPressedEquals);
    }

    private void appendDigit(String d) {
        if (lastPressedEquals && pendingOp == null) {
            currentInput.setLength(0);
            lastPressedEquals = false;
        }
        if (currentInput.length() >= MAX_LEN) return;
        if (currentInput.toString().equals("0")) {
            if (!d.equals("0")) {
                currentInput.setLength(0);
                currentInput.append(d);
            }
        } else {
            currentInput.append(d);
        }
        updateDisplay();
    }

    private void appendDot() {
        if (lastPressedEquals && pendingOp == null) {
            currentInput.setLength(0);
            lastPressedEquals = false;
        }
        if (currentInput.indexOf(".") >= 0) return;
        if (currentInput.length() == 0) currentInput.append("0.");
        else currentInput.append(".");
        updateDisplay();
    }

    private void setOperator(char op) {
        if (currentInput.length() == 0 && firstValue == null) return;
        if (firstValue == null) {
            firstValue = parseCurrentInputOrZero();
        } else if (currentInput.length() > 0) {
            double second = parseCurrentInputOrZero();
            Double res = applyOpSafe(firstValue, second, pendingOp == null ? op : pendingOp);
            if (res == null) { showError(); return; }
            firstValue = res;
            txtDisplay.setText(formatDisplay(doubleToString(res)));
        }
        currentInput.setLength(0);
        pendingOp = op;
        lastPressedEquals = false;
    }

    private void calculateResult() {
        if (pendingOp == null) {
            if (currentInput.length() == 0 && firstValue != null)
                txtDisplay.setText(formatDisplay(doubleToString(firstValue)));
            else updateDisplay();
            lastPressedEquals = true;
            return;
        }
        double second = parseCurrentInputOrZero();
        Double res = applyOpSafe(firstValue == null ? 0.0 : firstValue, second, pendingOp);
        if (res == null) { showError(); return; }
        txtDisplay.setText(formatDisplay(doubleToString(res)));
        firstValue = null;
        pendingOp = null;
        currentInput.setLength(0);
        currentInput.append(doubleToString(res));
        lastPressedEquals = true;
    }

    private void clearAll() {
        currentInput.setLength(0);
        firstValue = null;
        pendingOp = null;
        lastPressedEquals = false;
        txtDisplay.setText(getString(R.string.zero));
    }

    private void backspace() {
        if (currentInput.length() > 0) {
            currentInput.deleteCharAt(currentInput.length() - 1);
            if (currentInput.length() == 0) txtDisplay.setText(getString(R.string.zero));
            else updateDisplay();
        }
    }

    private void toggleSign() {
        if (currentInput.length() == 0) {
            String disp = txtDisplay.getText().toString();
            if (!disp.equals(getString(R.string.zero)) && !disp.equals(getString(R.string.err_div_zero)) && !disp.equals(getString(R.string.err_nan))) {
                currentInput.append(disp.replace(",", ""));
            } else {
                currentInput.append("0");
            }
        }
        if (currentInput.length() > 0) {
            if (currentInput.charAt(0) == '-') currentInput.deleteCharAt(0);
            else if (!currentInput.toString().equals("0")) currentInput.insert(0, '-');
            updateDisplay();
        }
    }

    private void applySqrt() {
        double value = (currentInput.length() == 0 && lastPressedEquals)
                ? parseSafe(txtDisplay.getText().toString())
                : parseCurrentInputOrZero();

        if (value < 0) { showError(); return; }
        double res = Math.sqrt(value);
        currentInput.setLength(0);
        currentInput.append(doubleToString(res));
        txtDisplay.setText(formatDisplay(doubleToString(res)));
        firstValue = null;
        pendingOp = null;
        lastPressedEquals = false;
    }

    private void updateDisplay() {
        if (currentInput.length() == 0) txtDisplay.setText(getString(R.string.zero));
        else txtDisplay.setText(formatDisplay(currentInput.toString()));
    }

    private Double applyOpSafe(Double a, Double b, char op) {
        if (op == '+') return a + b;
        if (op == '-') return a - b;
        if (op == '*') return a * b;
        if (op == '/') { if (b == 0.0) return null; return a / b; }
        return b;
    }

    private void showError() {
        txtDisplay.setText(getString(R.string.err_div_zero));
        currentInput.setLength(0);
        firstValue = null;
        pendingOp = null;
        lastPressedEquals = false;
    }

    private double parseCurrentInputOrZero() {
        if (currentInput.length() == 0) return 0.0;
        return parseSafe(currentInput.toString());
    }

    private double parseSafe(String s) {
        try { return Double.parseDouble(s.replace(",", "")); }
        catch (Exception e) { return 0.0; }
    }

    private String doubleToString(double d) {
        if (Math.abs(d - Math.rint(d)) < 1e-12) return String.valueOf((long) Math.rint(d));
        String str = String.valueOf(d);
        if (str.length() > 16) {
            str = String.format(java.util.Locale.US, "%.10f", d);
            while (str.contains(".") && (str.endsWith("0") || str.endsWith("."))) {
                if (str.endsWith("0")) str = str.substring(0, str.length() - 1);
                if (str.endsWith(".")) str = str.substring(0, str.length() - 1);
            }
        }
        return str;
    }

    private String formatDisplay(String raw) { return raw; }
}
