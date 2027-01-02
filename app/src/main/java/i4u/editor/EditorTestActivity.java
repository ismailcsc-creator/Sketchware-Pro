package i4u.editor;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import pro.sketchware.R;

public class EditorTestActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 32, 32, 32);

        Button java = new Button(this);
        java.setText("Test Java Editor");

        Button xml = new Button(this);
        xml.setText("Test XML Editor");

        Button kotlin = new Button(this);
        kotlin.setText("Test Kotlin Editor");

        layout.addView(java);
        layout.addView(xml);
        layout.addView(kotlin);

        setContentView(layout);

        java.setOnClickListener(v -> openEditor(
            "Java Test",
            "public class HelloWorld {\\n" +
            "    public static void main(String[] args) {\\n" +
            "        System.out.println(\\"Hello World\\");\\n" +
            "    }\\n}",
            "java"
        ));

        xml.setOnClickListener(v -> openEditor(
            "XML Test",
            "<LinearLayout\\n" +
            "    xmlns:android=\\"http://schemas.android.com/apk/res/android\\"\\n" +
            "    android:layout_width=\\"match_parent\\"\\n" +
            "    android:layout_height=\\"match_parent\\">\\n" +
            "</LinearLayout>",
            "xml"
        ));

        kotlin.setOnClickListener(v -> openEditor(
            "Kotlin Test",
            "fun main() {\\n" +
            "    println(\\"Hello Kotlin\\")\\n" +
            "}",
            "kotlin"
        ));
    }

    private void openEditor(String title, String content, String language) {
        Intent intent = new Intent(this, CodeEditorActivity.class);
        intent.putExtra(CodeEditorActivity.EXTRA_TITLE, title);
        intent.putExtra(CodeEditorActivity.EXTRA_CONTENT, content);
        intent.putExtra(CodeEditorActivity.EXTRA_LANGUAGE, language);

        startActivityForResult(intent, 100);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == Activity.RESULT_OK && data != null) {
            String result = data.getStringExtra(CodeEditorActivity.RESULT_CONTENT);

            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Editor Result")
                .setMessage(result == null ? "" : result)
                .setPositiveButton("Close", null)
                .show();
        }
    }
}
