import pickle

with open("recommender.pkl", "rb") as f:
    data = pickle.load(f)

vectorizer = data["vectorizer"]
clf = data["classifier"]
post_lookup = data["post_lookup"]
user_likes = data["user_likes"]
post_id_list = data["post_id_list"]

def recommend(user_id, top_n=10, show_content=True):
    liked = user_likes.get(user_id, set())
    unseen_post_ids = [pid for pid in post_id_list if pid not in liked]

    if not unseen_post_ids:
        print(f"No unseen posts for user {user_id}.")
        return []

    unseen_texts = post_lookup.loc[unseen_post_ids]['content'].tolist()
    unseen_vectors = vectorizer.transform(unseen_texts)
    scores = clf.predict_proba(unseen_vectors)[:, 1]

    top_indices = scores.argsort()[::-1][:top_n]
    recommended_ids = [unseen_post_ids[i] for i in top_indices]

    if show_content:
        print(f"\nTop {top_n} Recommendations for User {user_id}:\n")
        for i, pid in enumerate(recommended_ids):
            content = post_lookup.loc[pid]['content']
            print(f"{i+1}. Post ID: {pid}")
            print(f"   Content: {content[:200]}{'...' if len(content) > 200 else ''}\n")

    return recommended_ids


recommend(123, top_n=5)  # Shows top 5 with content
