package dev.mobilecodex.app;

import android.app.Application;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import dev.mobilecodex.app.core.Texts;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=29, application=Application.class, qualifiers="en")
public class AppLanguageTest {
    @After public void cleanup(){Texts.configure(true,java.util.Map.of());}
    @Test public void deviceDefaultAndExplicitChoiceAreAppliedAndPersisted()throws Exception{
        var context=RuntimeEnvironment.getApplication();AppLanguage.initialize(context);
        assertEquals("Settings",Texts.t("설정"));AppLanguage.set(context,"ko");assertEquals("설정",Texts.t("설정"));
        AppLanguage.initialize(context);assertEquals("ko",AppLanguage.choice(context));
        AppLanguage.set(context,"en");assertEquals("Settings",Texts.t("설정"));assertEquals("user content",Texts.t("user content"));
        assertThrows(IllegalArgumentException.class,()->AppLanguage.set(context,"unsupported"));
    }
    @Test public void simplifiedChinesePersistsAndTranslatesNativeMessages() throws Exception {
        var context = RuntimeEnvironment.getApplication(); AppLanguage.initialize(context);
        AppLanguage.set(context, "zh-Hans");
        assertEquals("设置", Texts.t("설정"));
        assertEquals("设置", Texts.t("Settings"));
        assertEquals("zh", AppLanguage.locale(context).getLanguage());
        assertEquals("user content", Texts.t("user content"));
        assertNull(Texts.t(null));
        AppLanguage.initialize(context);
        assertEquals("zh-Hans", AppLanguage.choice(context));
        assertEquals("启用手机控制", Texts.t("휴대폰 제어 켜기"));
        assertEquals("5 小时", UsageWidgetRenderer.chipLabel(context, "session"));
        AppLanguage.set(context, "en");
        assertEquals("Settings", Texts.t("설정"));
    }
    @Test @Config(qualifiers="zh-rCN") public void chineseDeviceLanguageUsesSimplifiedChinese() throws Exception {
        var context = RuntimeEnvironment.getApplication();
        AppLanguage.initialize(context); AppLanguage.set(context, "system");
        assertEquals("设置", Texts.t("설정"));
        assertEquals("Mobile Codex 手机控制", context.getString(dev.mobilecodex.app.R.string.phone_use_label));
    }
}
