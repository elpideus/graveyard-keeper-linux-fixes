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

import java.io.InputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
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

    private static final String DLL = "Assembly-CSharp.dll";
    private static final String BACKUP = DLL + ".ultrawide-backup";
    private static final String HELPER = "GkWide.dll";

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
        help.setText("Controller and ultrawide fixes for the native Linux version of Graveyard Keeper in DroidDeck.\n\n"
                + "1. Close the game.\n2. Tap Grant access, pick DroidDeck in the side menu, then \"Use this folder\".\n"
                + "3. Tap Install both (or only the one you need).\n\n"
                + "For the ultrawide fix, then pick your screen's resolution in the game's options. A game update removes the fixes.");
        box.addView(help);
        button(box, "Grant access", this::pick);
        button(box, "Install both", () -> apply(true, true, true));
        button(box, "Install controller fix", () -> apply(true, true, false));
        button(box, "Install ultrawide fix", () -> apply(true, false, true));
        button(box, "Uninstall both", () -> apply(false, true, true));
        button(box, "Uninstall controller fix", () -> apply(false, true, false));
        button(box, "Uninstall ultrawide fix", () -> apply(false, false, true));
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
        status.setText("Access granted. Tap Install both.");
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

    private void apply(boolean install, boolean pad, boolean wide) {
        Uri tree = tree();
        if (tree == null) {
            status.setText("Tap Grant access first.");
            return;
        }
        for (Button b : buttons) b.setEnabled(false);
        status.setText("Working...");
        new Thread(() -> {
            StringBuilder message = new StringBuilder();
            if (pad) message.append("Controller fix: ").append(run(() -> controller(tree, install))).append('\n');
            if (wide) message.append("Ultrawide fix: ").append(run(() -> ultrawide(tree, install)));
            String text = message.toString().trim();
            runOnUiThread(() -> {
                status.setText(text);
                for (Button b : buttons) b.setEnabled(true);
            });
        }).start();
    }

    private interface Step {
        String run() throws Exception;
    }

    private String run(Step step) {
        try {
            return step.run();
        } catch (Exception e) {
            return "Failed: " + e.getMessage() + "\nTry Grant access again.";
        }
    }

    private String ultrawide(Uri tree, boolean install) throws Exception {
        String data = dataFolder(tree);
        String folder = data == null ? null : children(tree, data).get("Managed");
        if (folder == null) return "Game not found in that folder. Is the native Linux version installed? "
                + "If it is on an SD card, grant access to that Steam library instead.";
        Map<String, String> files = children(tree, folder);
        if (!files.containsKey(DLL)) return "Assembly-CSharp.dll is missing. Verify the game's files in Steam.";
        WidePatcher patcher = new WidePatcher(asset("Assembly-CSharp.gkw"));
        byte[] current = read(tree, files.get(DLL));
        byte[] hash = WidePatcher.sha256(current);
        boolean original = Arrays.equals(hash, patcher.original), patched = Arrays.equals(hash, patcher.patched);
        if (install) {
            if (patched) return "The fix is already installed.";
            if (!original) return "This version of the game is not supported (or another mod changed it). Nothing was changed.";
            byte[] result = patcher.apply(current);
            write(tree, folder, files, BACKUP, current);
            write(tree, folder, files, HELPER, asset(HELPER));
            write(tree, folder, files, DLL, result);
            return "Installed. Start the game and pick your screen's resolution in its options.";
        }
        if (!original) {
            byte[] backup = files.containsKey(BACKUP) ? read(tree, files.get(BACKUP)) : null;
            if (!patched || backup == null || !Arrays.equals(WidePatcher.sha256(backup), patcher.original))
                return "Cannot restore safely. Verify the game's files in Steam.";
            write(tree, folder, files, DLL, backup);
        }
        if (files.containsKey(HELPER))
            DocumentsContract.deleteDocument(getContentResolver(), DocumentsContract.buildDocumentUriUsingTree(tree, files.get(HELPER)));
        return "Removed. The game is as it was.";
    }

    private byte[] asset(String name) throws Exception {
        try (InputStream in = getAssets().open(name)) {
            return WidePatcher.readAll(in);
        }
    }

    private byte[] read(Uri tree, String id) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, id))) {
            return WidePatcher.readAll(in);
        }
    }

    /** Writes a file in the Managed folder, creating it if needed, and reads it back. */
    private void write(Uri tree, String folder, Map<String, String> files, String name, byte[] data) throws Exception {
        Uri uri = files.containsKey(name)
                ? DocumentsContract.buildDocumentUriUsingTree(tree, files.get(name))
                : DocumentsContract.createDocument(getContentResolver(),
                        DocumentsContract.buildDocumentUriUsingTree(tree, folder), "application/octet-stream", name);
        try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
            out.write(data);
        }
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (!Arrays.equals(WidePatcher.readAll(in), data)) throw new Exception(name + " was not written correctly");
        }
    }

    private String controller(Uri tree, boolean install) throws Exception {
        int wanted = install ? PadPatcher.FIXED : PadPatcher.ORIGINAL;
        String folder = dataFolder(tree);
        if (folder == null) return "Game not found in that folder. Is the native Linux version installed? "
                + "If it is on an SD card, grant access to that Steam library instead.";
        Uri file = null;
        PadPatcher.Hit hit = null;
        int count = 0;
        for (Map.Entry<String, String> entry : children(tree, folder).entrySet()) {
            if (!PadPatcher.isDataFile(entry.getKey())) continue;
            Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree, entry.getValue());
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                for (PadPatcher.Hit h : PadPatcher.find(in)) {
                    file = uri;
                    hit = h;
                    count++;
                }
            }
        }
        if (count != 1) return "Expected the setting once, found it " + count
                + " times. The game may have been updated; nothing was changed.";
        if (hit.state == wanted) return install ? "The fix is already installed." : "The fix is not installed.";
        ByteBuffer value = ByteBuffer.wrap(PadPatcher.bytes(PadPatcher.STATES[wanted]));
        try (ParcelFileDescriptor fd = getContentResolver().openFileDescriptor(file, "rw");
             FileOutputStream out = new FileOutputStream(fd.getFileDescriptor())) {
            out.getChannel().write(value, hit.offset);
        }
        return install ? "Installed. Start the game." : "Removed. The game is as it was.";
    }
}
