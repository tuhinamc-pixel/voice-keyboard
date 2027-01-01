package com.banglavoice.kb;

import android.content.Intent;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.speech.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class VoiceKeyboard extends InputMethodService implements RecognitionListener {
    private SpeechRecognizer recognizer;
    private Button mic, lang, dateButton;
    private TextView status;
    private boolean bangla = true, addDate = true, dated = false, listening = false;

    @Override
    public View onCreateInputView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(12, 12, 12, 48);
        root.setBackgroundColor(0xFF202124);
        status = new TextView(this);
        status.setTextColor(0xFFFFFFFF);
        status.setGravity(Gravity.CENTER);
        status.setText("মাইক চেপে বলুন");
        root.addView(status);

        LinearLayout top = row(root);
        lang = key(top, "বাংলা", v -> {
            bangla = !bangla;
            lang.setText(bangla ? "বাংলা" : "English");
        });
        dateButton = key(top, "তারিখ: চালু", v -> {
            addDate = !addDate;
            dateButton.setText(addDate ? "তারিখ: চালু" : "তারিখ: বন্ধ");
        });

        mic = key(row(root), "🎤 বলুন", v -> { if (listening) recognizer.stopListening(); else listen(); });
        mic.setMinHeight(180);

        LinearLayout bottom = row(root);
        key(bottom, "🌐", v -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        key(bottom, "স্পেস", v -> type(" "));
        key(bottom, "⌫", v -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL));
        key(bottom, "⏎", v -> sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER));
        return root;
    }

    private LinearLayout row(LinearLayout root) {
        LinearLayout r = new LinearLayout(this);
        root.addView(r);
        return r;
    }

    private Button key(LinearLayout r, String text, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(click);
        r.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        return b;
    }

    private void listen() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != 0) {
            status.setText("অ্যাপটি খুলে মাইকের অনুমতি দিন");
            return;
        }
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(this);
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, bangla ? "bn-BD" : "en-US");
        recognizer.startListening(i);
        listening = true;
        mic.setText("⏹ থামুন");
        status.setText("শুনছি...");
    }

    private void type(String s) {
        InputConnection c = getCurrentInputConnection();
        if (c != null) c.commitText(s, 1);
    }

    private String today() {
        String d = new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());
        if (!bangla) return "Date: " + d + "\n";
        StringBuilder out = new StringBuilder("তারিখ: ");
        for (char ch : d.toCharArray())
            out.append(ch >= '0' && ch <= '9' ? (char) ('০' + ch - '0') : ch);
        return out + "\n";
    }

    private String tidy(String s) {
        s = " " + s + " ";
        String[][] words = {{"দাঁড়ি", "।"}, {"কমা", ","}, {"প্রশ্নবোধক চিহ্ন", "?"}, {"নতুন লাইন", "\n"},
                {"full stop", "."}, {"comma", ","}, {"question mark", "?"}, {"new line", "\n"}};
        for (String[] w : words) s = s.replace(" " + w[0] + " ", w[1] + " ");
        return s.replace("\n ", "\n").replaceAll("^ +", "");
    }

    private void done(String message) {
        listening = false;
        mic.setText("🎤 বলুন");
        status.setText(message);
    }

    @Override
    public void onResults(Bundle results) {
        ArrayList<String> list = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list != null && !list.isEmpty()) {
            if (addDate && !dated) { type(today()); dated = true; }
            type(tidy(list.get(0)));
        }
        done("মাইক চেপে বলুন");
    }

    @Override public void onError(int e) { done("শোনা যায়নি, আবার চেষ্টা করুন (" + e + ")"); }

    @Override
    public void onStartInput(EditorInfo info, boolean restarting) {
        super.onStartInput(info, restarting);
        if (!restarting) dated = false;
    }

    @Override
    public void onFinishInputView(boolean finishing) {
        if (recognizer != null) recognizer.cancel();
        if (mic != null) done("মাইক চেপে বলুন");
        super.onFinishInputView(finishing);
    }

    @Override
    public void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        super.onDestroy();
    }

    @Override public void onReadyForSpeech(Bundle b) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float f) {}
    @Override public void onBufferReceived(byte[] b) {}
    @Override public void onEndOfSpeech() {}
    @Override public void onPartialResults(Bundle b) {}
    @Override public void onEvent(int t, Bundle b) {}
}
