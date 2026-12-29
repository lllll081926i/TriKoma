import json
import unittest
from unittest.mock import patch

import requests

import update_tags as tags


class TagUpdateTest(unittest.TestCase):
    def test_count_change_keeps_one_row_per_id(self):
        old = [[1, "tag", 10, 3]]
        online = tags.TagInfo(1, "tag", 25, 3)
        with patch.object(tags, "get_tags", return_value=[online, online]), \
                patch("builtins.open", unittest.mock.mock_open(read_data="2")) as files, \
                patch.object(json, "load", return_value=old), patch.object(json, "dump") as dump:
            tags.main()
            self.assertEqual(dump.call_count, 2)
            self.assertEqual(dump.call_args.args[0], [[1, "tag", 25, 3]])
            files().write.assert_called_with("3\n")

    def test_timeouts_and_rate_limits_stop_after_three_attempts(self):
        for error in (requests.Timeout(), 429, 503):
            response = requests.Response()
            with patch.object(tags.requests, "get") as get, patch.object(tags.time, "sleep") as sleep:
                if isinstance(error, int):
                    response.status_code = error
                    get.return_value = response
                else:
                    get.side_effect = error
                with self.assertRaises(requests.RequestException):
                    tags.make_api_request("tags/test")
                self.assertEqual(get.call_count, 3)
                self.assertEqual(get.call_args.kwargs["timeout"], (5, 20))
                self.assertEqual(sleep.call_count, 2)


if __name__ == "__main__":
    unittest.main()
