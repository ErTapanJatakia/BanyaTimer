import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
MANIFEST = Path("app/src/main/AndroidManifest.xml")

class ManifestSecurityTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.root = ET.parse(MANIFEST).getroot()
        cls.application = cls.root.find("application")

    def test_cleartext_traffic_is_disabled(self):
        self.assertEqual(self.application.get(ANDROID + "usesCleartextTraffic"), "false")

    def test_application_does_not_request_internet_permission(self):
        permissions = {node.get(ANDROID + "name") for node in self.root.findall("uses-permission")}
        self.assertNotIn("android.permission.INTERNET", permissions)

    def test_widget_action_receiver_is_not_exported(self):
        receiver = next(node for node in self.application.findall("receiver")
                        if node.get(ANDROID + "name") == ".BanyaTimerWidgetActionReceiver")
        self.assertEqual(receiver.get(ANDROID + "exported"), "false")

    def test_exported_widget_provider_has_only_platform_update_action(self):
        receiver = next(node for node in self.application.findall("receiver")
                        if node.get(ANDROID + "name") == ".BanyaTimerWidgetProvider")
        self.assertEqual(receiver.get(ANDROID + "exported"), "true")
        actions = {node.get(ANDROID + "name") for node in receiver.findall("./intent-filter/action")}
        self.assertEqual(actions, {"android.appwidget.action.APPWIDGET_UPDATE"})

    def test_boot_receiver_is_system_permission_protected(self):
        receiver = next(node for node in self.application.findall("receiver")
                        if node.get(ANDROID + "name") == ".TimerBootReceiver")
        self.assertEqual(receiver.get(ANDROID + "exported"), "true")
        self.assertEqual(receiver.get(ANDROID + "permission"), "android.permission.RECEIVE_BOOT_COMPLETED")

    def test_alarm_receiver_is_private(self):
        receiver = next(node for node in self.application.findall("receiver")
                        if node.get(ANDROID + "name") == ".TimerAlarmReceiver")
        self.assertEqual(receiver.get(ANDROID + "exported"), "false")

    def test_quick_settings_service_is_system_bound(self):
        service = next(node for node in self.application.findall("service")
                       if node.get(ANDROID + "name") == ".BanyaTimerTileService")
        self.assertEqual(service.get(ANDROID + "exported"), "true")
        self.assertEqual(service.get(ANDROID + "permission"), "android.permission.BIND_QUICK_SETTINGS_TILE")

    def test_app_data_backup_is_disabled(self):
        self.assertEqual(self.application.get(ANDROID + "allowBackup"), "false")

    def test_launcher_activity_is_the_only_exported_activity(self):
        activities = self.application.findall("activity")
        self.assertEqual(len(activities), 1)
        activity = activities[0]
        self.assertEqual(activity.get(ANDROID + "name"), ".MainActivity")
        self.assertEqual(activity.get(ANDROID + "exported"), "true")
        actions = {node.get(ANDROID + "name") for node in activity.findall("./intent-filter/action")}
        categories = {node.get(ANDROID + "name") for node in activity.findall("./intent-filter/category")}
        self.assertEqual(actions, {"android.intent.action.MAIN"})
        self.assertEqual(categories, {"android.intent.category.LAUNCHER"})

