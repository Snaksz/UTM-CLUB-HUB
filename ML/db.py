import psycopg
import configparser
import logging

"""
Config file template:

[database]
DB_NAME = your_db_name
DB_USER = your_db_user
DB_PASS = your_db_password
DB_HOST = localhost
DB_PORT = 5432
"""

""" Class to connect to DB.
Usage: async with AsyncDatabase() as cur: ...

Note the function in which this is used must be async
"""
class AsyncDatabase:
    def __init__(self, config_path="config.ini"):
        self.config = configparser.ConfigParser()
        self.config.read(config_path)
        self.db = self.config["database"]
        self.logger = logging.getLogger(__name__)

    async def __aenter__(self):
        self.conn = await psycopg.AsyncConnection.connect(
            dbname=self.db["DB_NAME"],
            user=self.db["DB_USER"],
            password=self.db["DB_PASS"],
            host=self.db["DB_HOST"],
            port=self.db["DB_PORT"],
        )
        self.cur = self.conn.cursor(row_factory=psycopg.rows.dict_row)  # Optional dict result
        self.logger.info("Database Connection Opened")
        return self.cur

    async def __aexit__(self, exc_type, exc_value, traceback):
        if exc_type:
            await self.conn.rollback()
            self.logger.error(f"Transaction rolled back: {exc_value}")
        else:
            await self.conn.commit()
            self.logger.info("Transaction Committed")
        await self.cur.close()
        await self.conn.close()
