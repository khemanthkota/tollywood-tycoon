"""Reference guidance; does not change simulation outcomes."""
def craft_hint(name, importance, difficulty):
    if difficulty not in ("easy", "normal", "expert"):
        raise ValueError("Unknown difficulty")
    if not 0 <= importance <= 100:
        raise ValueError("Invalid importance")
    if difficulty == "expert":
        return None
    priority = "Very important" if importance >= 80 else "Important" if importance >= 50 else "Lower priority"
    if difficulty == "normal":
        return priority
    advice = ("Choose a good team for this job." if importance >= 80 else
              "Balance quality and cost." if importance >= 50 else
              "Look for savings without cutting safety or required work.")
    return f"{name}: {priority}. {advice}"

TUTORIAL = (
    ("Choose a story", "Pick the kind of movie you want to make."),
    ("Choose your team", "Find actors and a director who fit your story."),
    ("Plan your money", "Keep enough money to finish and promote your movie."),
    ("Make your movie", "Solve problems and keep your team on schedule."),
    ("Release your movie", "Choose a good date and tell people about your movie."),
    ("Check your results", "Compare the money you earned with the money you spent."),
)
