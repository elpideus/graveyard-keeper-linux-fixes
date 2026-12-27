package com.elpideus.gkcontrollerfix;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private static final String DROIDDECK = "com.droiddeck.launcher";
    private static final String GAME = "Graveyard Keeper";
    private static final String DATA = "Graveyard Keeper_Data";
    /** Where the game can sit, relative to whichever folder the user granted. */
    private static final String[] PATHS = {
            "files/linuxfs/root/.local/share/Steam/steamapps/common/" + GAME + "/" + DATA,
            "linuxfs/root/.local/share/Steam/steamapps/common/" + GAME + "/" + DATA,
            "root/.local/share/Steam/steamapps/common/" + GAME + "/" + DATA,
            "steamapps/common/" + GAME + "/" + DATA,
            "common/" + GAME + "/" + DATA,
            GAME + "/" + DATA,
            DATA,
    };

    private TextView status;
    private Button update;
    private final List<Button> buttons = new ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad * 2, pad, pad);
        TextView help = new TextView(this);
        help.setTextSize(16);
        help.setText("Controller fix for the native Linux version of Graveyard Keeper in DroidDeck.\n\n"
                + "1. Close the game.\n2. Tap Grant access, pick DroidDeck in the side menu, then \"Use this folder\".\n"
                + "3. Tap Install.\n\nRun Install again after a game update.");
        box.addView(help);
        button(box, "Grant access", this::pick);
        button(box, "Install", () -> apply(Patcher.FIXED));
        button(box, "Uninstall", () -> apply(Patcher.ORIGINAL));
        update = new Button(this);
        update.setVisibility(View.GONE);
        update.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Updates.PAGE))));
        box.addView(update);
        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, pad, 0, 0);
        box.addView(status);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);
        status.setText(tree() == null ? "Access not granted yet." : "Access granted.");
        checkForUpdate();
    }

    private void checkForUpdate() {
        new Thread(() -> {
            try {
                String installed = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                String latest = Updates.latest();
                if (Updates.isNewer(latest, installed)) {
                    runOnUiThread(() -> {
                        update.setText("Version " + latest + " is out. Download");
                        update.setVisibility(View.VISIBLE);
                    });
                }
            } catch (Exception ignored) {
                // offline or GitHub unreachable: the fix works without it
            }
        }).start();
    }

    private void button(LinearLayout box, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
        buttons.add(b);
    }

    private void pick() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                DocumentsContract.buildDocumentUri(DROIDDECK + ".documents", "/data/user/0/" + DROIDDECK));
        startActivityForResult(intent, 1);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        getContentResolver().takePersistableUriPermission(data.getData(),
                Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        getPreferences(MODE_PRIVATE).edit().putString("tree", data.getDataString()).apply();
        status.setText("Access granted. Tap Install.");
    }

    private Uri tree() {
        String saved = getPreferences(MODE_PRIVATE).getString("tree", null);
        return saved == null ? null : Uri.parse(saved);
    }

    private Map<String, String> children(Uri tree, String id) {
        Map<String, String> out = new LinkedHashMap<>();
        Uri uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, id);
        String[] columns = {Document.COLUMN_DISPLAY_NAME, Document.COLUMN_DOCUMENT_ID};
        try (Cursor c = getContentResolver().query(uri, columns, null, null, null)) {
            while (c != null && c.moveToNext()) out.put(c.getString(0), c.getString(1));
        }
        return out;
    }

    private String dataFolder(Uri tree) {
        for (String path : PATHS) {
            String id = DocumentsContract.getTreeDocumentId(tree);
            for (String part : path.split("/")) {
                id = children(tree, id).get(part);
                if (id == null) break;
            }
            if (id != null) return id;
        }
        return null;
    }

    private void apply(int wanted) {
        Uri tree = tree();
        if (tree == null) {
            status.setText("Tap Grant access first.");
            return;
        }
        for (Button b : buttons) b.setEnabled(false);
        status.setText("Working...");
        new Thread(() -> {
            String message;
            try {
                message = patch(tree, wanted);
            } catch (Exception e) {
                message = "Failed: " + e.getMessage() + "\nTry Grant access again.";
            }
            String text = message;
            runOnUiThread(() -> {
                status.setText(text);
                for (Button b : buttons) b.setEnabled(true);
            });
        }).start();
    }

    private String patch(Uri tree, int wanted) throws Exception {
        String folder = dataFolder(tree);
        if (folder == null) return "Game not found in that folder. Is the native Linux version installed? "
                + "If it is on an SD card, grant access to that Steam library instead.";
        Uri file = null;
        Patcher.Hit hit = null;
        int count = 0;
        for (Map.Entry<String, String> entry : children(tree, folder).entrySet()) {
            if (!Patcher.isDataFile(entry.getKey())) continue;
            Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree, entry.getValue());
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                for (Patcher.Hit h : Patcher.find(in)) {
                    file = uri;
                    hit = h;
                    count++;
                }
            }
        }
        if (count != 1) return "Expected the setting once, found it " + count
                + " times. The game may have been updated; nothing was changed.";
        boolean install = wanted == Patcher.FIXED;
        if (hit.state == wanted) return install ? "The fix is already installed." : "The fix is not installed.";
        ByteBuffer value = ByteBuffer.wrap(Patcher.bytes(Patcher.STATES[wanted]));
        try (ParcelFileDescriptor fd = getContentResolver().openFileDescriptor(file, "rw");
             FileOutputStream out = new FileOutputStream(fd.getFileDescriptor())) {
            out.getChannel().write(value, hit.offset);
        }
        return install ? "Installed. Start the game." : "Removed. The game is as it was.";
    }
}
