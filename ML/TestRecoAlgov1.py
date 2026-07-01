import pandas as pd
import pickle
import json

# --- Load model ---
with open("poster_recommender_model.pkl", "rb") as model_file:
    model = pickle.load(model_file)

# --- Load CSV data ---
df = pd.read_csv("recco_data.csv")

# --- Set the user you want to generate recommendations for ---
user_id_to_predict = 30  # 🔁 Change this as needed

# --- Get all unique posters (excluding the user themselves) ---
unique_posters = df["poster_id"].unique()
unique_posters = [pid for pid in unique_posters if pid != user_id_to_predict]

# --- Build candidate DataFrame ---
candidate_df = pd.DataFrame({
    "user_id": user_id_to_predict,
    "poster_id": unique_posters
})

# --- Merge in like_count and has_viewed ---
like_counts = df[df["user_id"] == user_id_to_predict].groupby("poster_id")["like_count"].max().reset_index()
candidate_df = candidate_df.merge(like_counts, on="poster_id", how="left")

viewed_flags = df[df["user_id"] == user_id_to_predict].groupby("poster_id")["has_viewed"].max().reset_index()
candidate_df = candidate_df.merge(viewed_flags, on="poster_id", how="left")

# --- Fill missing values ---
candidate_df["like_count"] = candidate_df["like_count"].fillna(0)
candidate_df["has_viewed"] = candidate_df["has_viewed"].fillna(0)

# --- Predict probabilities ---
features = ["user_id", "poster_id", "like_count", "has_viewed"]
candidate_df["like_probability"] = model.predict_proba(candidate_df[features])[:, 1]

# --- Filter out low-likelihood recommendations (< 10%) ---
filtered_df = candidate_df[candidate_df["like_probability"] >= 0.10]

# --- Sort and build final list ---
sorted_posters = filtered_df.sort_values(by="like_probability", ascending=False)
recommended_ids = sorted_posters["poster_id"].tolist()

# --- Output JSON ---
output = {"recommended_posters": recommended_ids}
print(json.dumps(output, indent=2))
