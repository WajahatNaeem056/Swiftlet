import os, sys, unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "python"))
import direct


class RedirectCookie(unittest.TestCase):
    def setUp(self):
        direct._headers.clear()
        direct._headers["https://a.example/f"] = {"Cookie": "s=1", "Referer": "https://a.example/"}

    def test_same_host_keeps_address_and_cookie(self):
        url = "https://a.example/f"
        self.assertEqual(direct._moved(url, url, "https://a.example/g"), url)

    def test_other_host_gets_no_cookie(self):
        url = "https://a.example/f"
        final = "https://cdn.example/g"
        self.assertEqual(direct._moved(url, url, final), final)
        self.assertNotIn("Cookie", direct._headers[final])
        self.assertIn("Referer", direct._headers[final])


if __name__ == "__main__":
    unittest.main()
