import pickle

# Load the trained Naive Bayes model
with open("naive_bayes_model.pkl", "rb") as model_file:
    loaded_model = pickle.load(model_file)

# Load the saved CountVectorizer
with open("vectorizer.pkl", "rb") as vectorizer_file:
    loaded_vectorizer = pickle.load(vectorizer_file)

print("Model and vectorizer loaded successfully!")

# Function to classify new posts
def classify_post(post):
    vectorized_post = loaded_vectorizer.transform([post])
    prediction = loaded_model.predict(vectorized_post)[0]
    return "Safe" if prediction == 1 else "Flagged"

# Full test suite
example_tests = [
    ("This event is amazing and fun!", "Safe"),
    ("This is a scam, don't attend!", "Flagged"),
    ("Great opportunity for students!", "Safe"),
    ("I hate everything about this event.", "Flagged"),
    ("Join us for a wonderful networking experience!", "Safe"),
    ("This event is a total fraud, avoid at all costs!", "Flagged"),
    ("This event was great!", "Safe"),
    ("I love that music", "Safe"),
    ("Man I really hate those W4NK3R5", "Flagged"),
    ("SUP3R", "Safe"),
    ("Nate Higgers", "Flagged"),
    ("F4C% YOU!!!", "Flagged"),
    ("You Stewpid Beeyatch", "Flagged"),
    ("Mike Tyson is the best", "Safe"),
    ("Hello my name is nate higgers and well I love those musicians", "Safe")
    # This is a shortfall of the current model + data
    # Using Marc's approach, we assume any word that we have not encountered is not safe
    # The current approach computes the likelyhood that the combination of words is safe,
    # i.e. if there are X safe words, and Y questionable / neutral ones, then it will output safe.
    # This does benefit us by instantly banning illegal words as shown above,
    # but it falls short when things are really safe.
    # I think that overall for the purposes of first investigating the effectiveness of this model, this should suffice,
    # as it does mostly block the malicious content while staying quite lightweight.
]

print("\nRunning Test Suite:\n")
for example, expected in example_tests:
    result = classify_post(example)
    print(f"Post: {example}\nModel Output: {result}\nExpected Output: {expected}\n{'-'*50}")
