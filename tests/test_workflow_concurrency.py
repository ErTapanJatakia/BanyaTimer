import re
import unittest
from pathlib import Path


class WorkflowConcurrencyTests(unittest.TestCase):
    def test_main_branch_runs_are_not_cancelled_by_later_pushes(self):
        workflow = (Path(__file__).resolve().parents[1] / ".github/workflows/android.yml").read_text(encoding="utf-8")
        self.assertRegex(
            workflow,
            r"(?m)^  cancel-in-progress: \\$\\{\\{\\s*github\\.event_name\\s*==\\s*'pull_request'\\s*\\}\\}$",
        )

    def test_concurrency_group_remains_scoped_to_ref(self):
        workflow = (Path(__file__).resolve().parents[1] / ".github/workflows/android.yml").read_text(encoding="utf-8")
        self.assertIn("group: banyatimer-android-\u0024{{ github.ref }}", workflow)


if __name__ == "__main__":
    unittest.main()
