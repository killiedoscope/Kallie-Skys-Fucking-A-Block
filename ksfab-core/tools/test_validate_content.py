import unittest

from validate_content import unique_object, validate_quests


def quest(key, parents=(), mod=None):
    return dict(id=key, chapter="Test chapter", title="Example", description="Example text",
                kind="acknowledge", target="", count=1, requires=list(parents),
                reward=None, rewardCount=0, mod=mod)


class ContentValidationTests(unittest.TestCase):
    def test_branched_graph(self):
        rows = [quest("start"), quest("left", ["start"]), quest("right", ["start"]),
                quest("end", ["left", "right"])]
        self.assertEqual(set(validate_quests(rows)), {"start", "left", "right", "end"})

    def test_duplicate_id(self):
        with self.assertRaisesRegex(ValueError, "duplicate quest ID"):
            validate_quests([quest("start"), quest("start")])

    def test_missing_parent(self):
        with self.assertRaisesRegex(ValueError, "Missing prerequisite"):
            validate_quests([quest("start", ["missing"])])

    def test_cycle(self):
        with self.assertRaisesRegex(ValueError, "Circular prerequisite"):
            validate_quests([quest("a", ["b"]), quest("b", ["a"])])

    def test_missing_mod_cannot_strand_a_branch(self):
        with self.assertRaisesRegex(ValueError, "can disappear"):
            validate_quests([quest("a", mod="example"), quest("b", ["a"])])

    def test_duplicate_json_property(self):
        with self.assertRaisesRegex(ValueError, "duplicate JSON property"):
            unique_object([("id", "a"), ("id", "b")])
