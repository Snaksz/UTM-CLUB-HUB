import asyncio
from db import AsyncDatabase
import configparser
import pickle
import sklearn
from psycopg.rows import dict_row

class TableData:
    def __init__(self, table_name: str, id_col_name: str):
        self.table_name = table_name
        self.id_col_name = id_col_name


def compliant_content(content: str) -> bool:
    """ Return True iff content has been verified to be ok by the model"""
    # Load the trained Naive Bayes model
    with open("naive_bayes_model.pkl", "rb") as model_file:
        loaded_model = pickle.load(model_file)

    # Load the saved CountVectorizer
    with open("vectorizer.pkl", "rb") as vectorizer_file:
        loaded_vectorizer = pickle.load(vectorizer_file)

    vectorized_post = loaded_vectorizer.transform([content])
    prediction = loaded_model.predict(vectorized_post)[0]
    
    return prediction == 1


async def redact_row(cur: AsyncDatabase, table_data: TableData, row) -> None:
    query = f"UPDATE {table_data.table_name} SET redacted = true WHERE {table_data.id_col_name} = %s"
    await cur.execute(query, (row[table_data.id_col_name], ))


async def get_user_email_by_id(cur: AsyncDatabase, user_id: int) -> str:
    query = "SELECT * FROM users WHERE user_id = %s"
    rows = await cur.execute(query, (user_id, ))
    rows = await rows.fetchall()
    return rows[0]["email"]


def compose_email_body(table_data, row):
    body = f"We have restricted the following {'post' if table_data.table_name == 'posts' else 'comment'} on the platform\n"
    body += f"ID: {row['post_id' if table_data.table_name == 'posts' else 'comment_id']}\n"
    body += f"Content: {row['content']}\n\n"
    body += f"This behaviour is absolutely unacceptable on our platform, at least according to this artificial (un)intelligence model. "
    body += f"If you disagree with its decision, reply to this email with a short justification. "
    body += f"We will revoke this decision if your request is found reasonable.\n\n"
    body += "Cheers,\nUTMClubHub team"
    return body


async def add_deleted_notice_to_email_list(cur: AsyncDatabase, table_data: TableData, row) -> None:
    query = "INSERT INTO email_list (recipient, subject, body, sent) VALUES(%s, %s, %s, false)"
    body = compose_email_body(table_data, row)
    await cur.execute(query, (await get_user_email_by_id(cur, row["user_id"]), "UTMClubHub: Your content has been removed", body))


async def handle_non_compliant_content(cur: AsyncDatabase, table_data: TableData, row) -> None:
    await redact_row(cur, table_data, row)
    await add_deleted_notice_to_email_list(cur, table_data, row)


async def handle_compliant_content(cur: AsyncDatabase, table_data: TableData, row) -> None:
    query = f"UPDATE {table_data.table_name} SET moderated = true WHERE {table_data.id_col_name} = %s"
    await cur.execute(query, (row[table_data.id_col_name], ))


async def check_all_content(table_data: TableData):
    async with AsyncDatabase() as cur:
        cur.row_factory = dict_row

        query = f"SELECT * FROM {table_data.table_name} WHERE moderated = false"
        rows = await cur.execute(query)
        rows = await rows.fetchall()
        for row in rows:
            #print(row)
            if not compliant_content(row["content"]):
                print(row)
                await handle_non_compliant_content(cur, table_data, row)
            else:
                await handle_compliant_content(cur, table_data, row)


if __name__ == "__main__":
    table_datas = [TableData("posts", "post_id"), 
                   TableData("comments", "comment_id")]
                   #TableData("events", "event_id")]
    for table_data in table_datas:
        asyncio.run(check_all_content(table_data))
