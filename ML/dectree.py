import pandas as pd
import scipy.sparse
from sklearn.model_selection import train_test_split
from sklearn.tree import DecisionTreeClassifier
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics import accuracy_score, classification_report
from joblib import dump, load


def load_bad_words(file_path="bad-words.txt"):
    """Loads bad words from a file into a set."""
    try:
        with open(file_path, "r") as file:
            bad_words = set(word.strip().lower() for word in file)
        return bad_words
    except FileNotFoundError:
        print("Warning: bad-words.txt not found. Defaulting to an empty bad words list.")
        return set()


def contains_bad_word(text, bad_words):
    """Checks if the text contains any words from the bad words list."""
    words = set(text.lower().split())
    return 1 if any(word in words for word in bad_words) else 0


def train_decision_tree(csv_path, max_depth=10, min_samples_split=2):
    # Load the bad words list
    bad_words = load_bad_words()

    # Load the training dataset (40,000 examples)
    df = pd.read_csv(csv_path)

    # Add new feature: does the content contain a bad word?
    df["contains_bad_word"] = df["content"].apply(lambda text: contains_bad_word(text, bad_words))

    # Extract features and labels
    X_text = df["content"]  # Text data for TF-IDF processing
    X_other = df[["num_event_ids", "modified_status", "num_images", "contains_bad_word"]]  # Numerical features
    y = df["type"]  # Classification target

    # Convert text into TF-IDF features
    vectorizer = TfidfVectorizer(max_features=1000, stop_words="english")

    # Transform text data into numerical format
    X_text_tfidf = vectorizer.fit_transform(X_text)

    # Combine TF-IDF features with other numerical features
    X_train = scipy.sparse.hstack((X_text_tfidf, X_other))

    # Initialize and train the Decision Tree model
    clf = DecisionTreeClassifier(max_depth=max_depth, min_samples_split=min_samples_split, random_state=42)
    clf.fit(X_train, y)

    # Save the trained model and vectorizer
    dump(clf, "trained_decision_tree.joblib")
    dump(vectorizer, "vectorizer.joblib")

    return clf, vectorizer


def evaluate_model(model, vectorizer, csv_path, dataset_name):
    # Load the bad words list
    bad_words = load_bad_words()

    # Load the dataset
    df = pd.read_csv(csv_path)

    # Add new feature: does the content contain a bad word?
    df["contains_bad_word"] = df["content"].apply(lambda text: contains_bad_word(text, bad_words))

    # Extract features and labels
    X_text = df["content"]
    X_other = df[["num_event_ids", "modified_status", "num_images", "contains_bad_word"]]
    y_true = df["type"]  # Actual labels

    # Transform text data using the same vectorizer
    X_text_tfidf = vectorizer.transform(X_text)

    # Combine TF-IDF features with numerical features
    X = scipy.sparse.hstack((X_text_tfidf, X_other))

    # Make predictions using the trained model
    y_pred = model.predict(X)

    # Evaluate performance
    accuracy = accuracy_score(y_true, y_pred)
    report = classification_report(y_true, y_pred, target_names=["Flagged", "Okay"])

    print(f"\nEvaluation on {dataset_name} Dataset:")
    print(f"Accuracy: {accuracy:.4f}")
    print(report)

    return accuracy


def predict_single_post(model, vectorizer, content, num_event_ids, modified_status, num_images):
    """
    Predicts whether a single post should be flagged or not.

    Parameters:
        model - The trained decision tree model
        vectorizer - The trained TF-IDF vectorizer
        content - The text of the post
        num_event_ids - Number of event IDs associated with the post
        modified_status - 1 if created_at == modified_at, 0 otherwise
        num_images - Number of images in the post

    Returns:
        Prediction (0 = Flagged, 1 = Okay)
    """
    import scipy.sparse

    # Load the bad words list
    bad_words = load_bad_words()

    # Convert content to TF-IDF vector
    content_tfidf = vectorizer.transform([content])

    # Check if content contains a bad word
    contains_bad = contains_bad_word(content, bad_words)

    # Convert numerical features to a sparse matrix
    numerical_features = scipy.sparse.csr_matrix([[num_event_ids, modified_status, num_images, contains_bad]])

    # Combine TF-IDF and numerical features
    X_input = scipy.sparse.hstack((content_tfidf, numerical_features))

    # Predict using the trained model
    prediction = model.predict(X_input)[0]

    # Map prediction to a readable output
    result = "Okay to Show" if prediction == 1 else "Flagged for Review"
    print(f"Prediction: {result} (Label: {prediction})")

    return prediction


if __name__ == "__main__":
    # Train model on the 40,000-example dataset
    model, vectorizer = train_decision_tree("large_40000_sample_posts.csv", max_depth=10, min_samples_split=5)

    # Load saved model and vectorizer
    model = load("trained_decision_tree.joblib")
    vectorizer = load("vectorizer.joblib")

    # # Evaluate on validation sets
    # val_acc1 = evaluate_model(model, vectorizer, "validation_10000_sample_posts.csv", "Validation Set 1")
    #
    # # Evaluate on test set
    # test_acc = evaluate_model(model, vectorizer, "test_10000_sample_posts.csv", "Test Set")
    #
    # # Report averages
    # avg_val_acc = val_acc1
    # print("\nFinal Summary:")
    # print(f"Average Validation Accuracy: {avg_val_acc:.4f}")
    # print(f"Test Accuracy: {test_acc:.4f}")

    # Example usage of predict_single_post function
    example_content = "I hate this stupid guy!"
    example_num_event_ids = 2
    example_modified_status = 0
    example_num_images = 1

    predict_single_post(model, vectorizer, example_content, example_num_event_ids, example_modified_status,
                        example_num_images)

    example_content = "The stock market is seeing major fluctuations today."
    example_num_event_ids = 6
    example_modified_status = 0
    example_num_images = 4

    predict_single_post(model, vectorizer, example_content, example_num_event_ids, example_modified_status,
                        example_num_images)

    example_content = "I love pizza"
    example_num_event_ids = 2
    example_modified_status = 0
    example_num_images = 1

    predict_single_post(model, vectorizer, example_content, example_num_event_ids, example_modified_status,
                        example_num_images)
