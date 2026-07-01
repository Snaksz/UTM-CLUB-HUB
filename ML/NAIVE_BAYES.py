import numpy as np
import pandas as pd
import matplotlib.pyplot as plt
import pickle
from sklearn.feature_extraction.text import CountVectorizer
from sklearn.naive_bayes import MultinomialNB
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, classification_report

# Load bad words from file
def load_bad_words(filepath):
    with open(filepath, "r", encoding="utf-8") as f:
        return set(word.strip().lower() for word in f.readlines())

bad_words = load_bad_words("bad-words.txt")

# Load Sentiment140 dataset from Parquet files
train_df = pd.read_parquet("0000 (1).parquet")  # Training set
test_df = pd.read_parquet("0000.parquet")  # Test set

def contains_bad_word(content, bad_words):
    """Check if a post contains any bad words."""
    words = content.lower().split()
    return any(word in bad_words for word in words)

# Map sentiment column to binary flagging
def classify_sentiment(row):
    """Classify a post as flagged (0) if it's negative or contains a bad word, else safe (1)."""
    return 0 if row["sentiment"] == 0 or contains_bad_word(row["text"], bad_words) else 1

# Apply classification
train_df["type"] = train_df.apply(classify_sentiment, axis=1)
test_df["type"] = test_df.apply(classify_sentiment, axis=1)

# Keep only relevant columns
train_df = train_df[["text", "type"]]
test_df = test_df[["text", "type"]]
train_df.columns = ["content", "type"]
test_df.columns = ["content", "type"]

# Vectorize text data
vectorizer = CountVectorizer(stop_words='english')
X_train = vectorizer.fit_transform(train_df["content"])
y_train = train_df["type"]
X_test = vectorizer.transform(test_df["content"])
y_test = test_df["type"]

# Train Naive Bayes classifier
model = MultinomialNB()
model.fit(X_train, y_train)

# Save the trained Naive Bayes model and vectorizer
with open("naive_bayes_model.pkl", "wb") as model_file:
    pickle.dump(model, model_file)

with open("vectorizer.pkl", "wb") as vectorizer_file:
    pickle.dump(vectorizer, vectorizer_file)

print("Model and vectorizer saved successfully!")

# Predictions
y_pred = model.predict(X_test)

# Evaluate model
accuracy = accuracy_score(y_test, y_pred)
print(f"Accuracy: {accuracy:.2f}")
print(classification_report(y_test, y_pred))
