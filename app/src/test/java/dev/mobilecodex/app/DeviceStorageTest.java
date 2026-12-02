package dev.mobilecodex.app;

import android.Manifest;
import android.app.Application;
import android.content.Context;
import android.os.Environment;
import java.io.File;
import java.nio.file.Files;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static dev.mobilecodex.app.core.Json.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 29, application = Application.class)
public class DeviceStorageTest {
    private Context context;
    private File folder;
    private DocumentStore store;
    private static final String DIR = "personal-agent-device-test";

    @Before public void setup() throws Exception {
        context = RuntimeEnvironment.getApplication();
        Shadows.shadowOf((Application) context).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        folder = new File(Environment.getExternalStorageDirectory(), DIR);
        if (!folder.isDirectory()) assertTrue(folder.mkdirs());
        store = DocumentStore.forDevice(context);
    }
    @After public void cleanup() throws Exception {
        if (folder != null && folder.exists()) try (var paths = Files.walk(folder.toPath())) {
            for (var path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }
    @Test public void deviceFilesDoNotUseOrSwitchTheChatWorkspace() throws Exception {
        DocumentStore workspace = new DocumentStore(context);
        String workspaceKey = workspace.key();
        String before = context.getSharedPreferences("projects", 0).getString("registry", "");
        DocumentStore device = DocumentStore.forDevice(context);
        device.commit(device.prepare("mobile_create", obj("path", DIR + "/test.txt", "content", "phone")));
        assertEquals("phone", device.read(DIR + "/test.txt").getString("content"));
        assertFalse(new File(context.getFilesDir(), "workspace/" + DIR + "/test.txt").exists());
        assertEquals(workspaceKey, workspace.key());
        assertEquals(before, context.getSharedPreferences("projects", 0).getString("registry", ""));
    }
    @Test public void editingRenamingMovingAndDeletingKeepVersionAndRecoveryChecks() throws Exception {
        String path = DIR + "/test.txt";
        store.commit(store.prepare("mobile_create", obj("path", path, "content", "before")));
        String hash = store.read(path).getString("sha256");
        store.commit(store.prepare("mobile_write", obj("path", path, "content", "after", "expectedSha256", hash)));
        assertThrows(Exception.class, () -> store.prepare("mobile_write", obj("path", path, "content", "stale", "expectedSha256", hash)));
        store.commit(store.prepare("mobile_rename", obj("path", path, "name", "renamed.txt")));
        store.commit(store.prepare("mobile_mkdir", obj("path", DIR + "/target")));
        store.commit(store.prepare("mobile_move", obj("path", DIR + "/renamed.txt", "destination", DIR + "/target")));
        JSONObject deleted = store.commit(store.prepare("mobile_delete", obj("path", DIR + "/target/renamed.txt")));
        assertFalse(new File(folder, "target/renamed.txt").exists());
        assertFalse(deleted.getString("recoveryId").isBlank());
        assertEquals("after", store.previewRecovery(deleted.getString("recoveryId")).getString("before"));
        JSONObject restore = store.recoveryMutation(deleted.getString("recoveryId"));
        store.commit(store.prepare(restore.getString("operation"), restore.getJSONObject("arguments")));
        assertEquals("after", store.read(DIR + "/target/renamed.txt").getString("content"));
        assertEquals(0, new DocumentStore(context).recoveryList().length());
    }
    @Test public void fileToolsAdvertiseAnOptionalStorageScope() throws Exception {
        var tools = dev.mobilecodex.app.core.ToolCatalog.all();
        for (int i = 0; i < tools.length(); i++) {
            JSONObject tool = tools.getJSONObject(i);
            String name = tool.getString("name");
            if (!dev.mobilecodex.app.core.ToolCatalog.READ.contains(name)
                && !dev.mobilecodex.app.core.ToolCatalog.WRITE.contains(name)) continue;
            JSONObject schema = tool.getJSONObject("inputSchema");
            assertEquals("[\"workspace\",\"device\"]", schema.getJSONObject("properties").getJSONObject("fileScope").getJSONArray("enum").toString());
            assertFalse(schema.getJSONArray("required").toString().contains("fileScope"));
        }
    }
    @Test public void permissionRevocationAndPathEscapesAreRejected() throws Exception {
        assertThrows(Exception.class, () -> store.read("../private.txt"));
        assertThrows(Exception.class, () -> store.read("/data/data/another.app/private.txt"));
        assertThrows(Exception.class, () -> store.prepare("mobile_delete", obj("path", "")));
        Shadows.shadowOf((Application) context).denyPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        assertThrows(Exception.class, () -> store.list(""));
        assertThrows(Exception.class, () -> store.prepare("mobile_create", obj("path", DIR + "/blocked.txt", "content", "blocked")));
        assertFalse(new File(folder, "blocked.txt").exists());
    }
    @Test public void engineRoutesDeviceRequestsAndPreservesReadOnlyMode() throws Exception {
        store.commit(store.prepare("mobile_create", obj("path", DIR + "/routing.txt", "content", "phone")));
        Engine engine = new Engine(context);
        try {
            assertEquals(context.getPackageName().endsWith(".personal") ? "danger-full-access" : "workspace-write",
                call(engine, "state", obj()).getString("permissions"));
            assertEquals("phone", call(engine, "files.read", obj("path", DIR + "/routing.txt", "fileScope", "device")).getString("content"));
            var mode = Engine.class.getDeclaredField("permissionMode"); mode.setAccessible(true); mode.set(engine, "read-only");
            assertThrows(java.util.concurrent.ExecutionException.class,
                () -> call(engine, "files.mutate", obj("fileScope", "device", "operation", "mobile_delete", "arguments", obj("path", DIR + "/routing.txt"))));
            assertTrue(new File(folder, "routing.txt").isFile());
            assertThrows(java.util.concurrent.ExecutionException.class,
                () -> call(engine, "files.read", obj("path", DIR + "/routing.txt", "fileScope", "invalid")));
        } finally {
            engine.io.shutdownNow();
            var timer = Engine.class.getDeclaredField("approvalTimer"); timer.setAccessible(true);
            ((java.util.concurrent.ScheduledExecutorService) timer.get(engine)).shutdownNow();
        }
    }
    private static JSONObject call(Engine engine, String action, JSONObject args) throws Exception {
        var result = new java.util.concurrent.CompletableFuture<JSONObject>();
        engine.handle(action, args, (value, error) -> {
            if (error == null) result.complete(value); else result.completeExceptionally(error);
        });
        return result.get(5, java.util.concurrent.TimeUnit.SECONDS);
    }
}
