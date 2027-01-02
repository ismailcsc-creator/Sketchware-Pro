package i4u.editor;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.langs.java.JavaLanguage;
import io.github.rosemoe.sora.widget.schemes.SchemeDarcula;

import mod.jbk.code.CodeEditorLanguages;
import pro.sketchware.R;

public class CodeEditorActivity extends AppCompatActivity {

    public static final String EXTRA_TITLE = "i4u.editor.TITLE";
    public static final String EXTRA_CONTENT = "i4u.editor.CONTENT";
    public static final String EXTRA_LANGUAGE = "i4u.editor.LANGUAGE";
    public static final String RESULT_CONTENT = "i4u.editor.RESULT_CONTENT";

    private CodeEditor editor;
    private String originalContent = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.i4u_code_editor);

        MaterialToolbar toolbar = findViewById(R.id.i4u_toolbar);
        editor = findViewById(R.id.i4u_editor);

        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (title == null || title.trim().isEmpty()) {
            title = "Code Editor";
        }
        toolbar.setTitle(title);

        originalContent = getIntent().getStringExtra(EXTRA_CONTENT);
        if (originalContent == null) {
            originalContent = "";
        }

        editor.setTypefaceText(Typeface.MONOSPACE);
        editor.setTextSize(15);
        editor.setWordwrap(false);
        editor.setColorScheme(new SchemeDarcula());
        editor.setText(originalContent);

        String language = getIntent().getStringExtra(EXTRA_LANGUAGE);
        if ("xml".equalsIgnoreCase(language)) {
            editor.setEditorLanguage(
                CodeEditorLanguages.loadTextMateLanguage(
                    CodeEditorLanguages.SCOPE_NAME_XML
                )
            );
        } else if ("kotlin".equalsIgnoreCase(language)) {
            editor.setEditorLanguage(
                CodeEditorLanguages.loadTextMateLanguage(
                    CodeEditorLanguages.SCOPE_NAME_KOTLIN
                )
            );
        } else {
            editor.setEditorLanguage(new JavaLanguage());
        }

        toolbar.setNavigationOnClickListener(v -> finish());

        MaterialButton undo = findViewById(R.id.i4u_undo);
        MaterialButton redo = findViewById(R.id.i4u_redo);
        MaterialButton save = findViewById(R.id.i4u_save);

        undo.setOnClickListener(v -> editor.undo());
        redo.setOnClickListener(v -> editor.redo());
        save.setOnClickListener(v -> saveResult());

        editor.requestFocus();
    }

    private void saveResult() {
        Intent result = new Intent();
        result.putExtra(RESULT_CONTENT, editor.getText().toString());
        setResult(Activity.RESULT_OK, result);
        Toast.makeText(this, "Editor result ready", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    public void onBackPressed() {
        if (!originalContent.equals(editor.getText().toString())) {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Discard changes?")
                .setMessage("Your edits have not been returned to the calling screen.")
                .setNegativeButton("Continue editing", null)
                .setPositiveButton("Discard", (dialog, which) -> finish())
                .show();
        } else {
            super.onBackPressed();
        }
    }
}
