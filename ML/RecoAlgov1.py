import pandas as pd
import pickle
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split
from sklearn.metrics import classification_report, accuracy_score

# Load your dataset
df = pd.read_csv("recco_data.csv")

# Features and labels
features = ["user_id", "poster_id", "like_count", "has_viewed"]
X = df[features]
y = df["is_liked"]

# Split the dataset for testing (optional, for evaluation)
X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

# Train the model
model = LogisticRegression(max_iter=1000)
model.fit(X_train, y_train)

# Save the model using pickle
with open("poster_recommender_model.pkl", "wb") as model_file:
    pickle.dump(model, model_file)

print("Model saved as poster_recommender_model.pkl")

# Evaluate the model
y_pred = model.predict(X_test)
print(f"Accuracy: {accuracy_score(y_test, y_pred):.2f}")
print(classification_report(y_test, y_pred))
