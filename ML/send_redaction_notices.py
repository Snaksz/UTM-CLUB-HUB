import asyncio
from email.message import EmailMessage
import aiosmtplib
from db import AsyncDatabase
from psycopg.rows import dict_row
import ssl

SMTP_SERVER = "localhost"
SMTP_PORT = 25

async def mark_sent(cur: AsyncDatabase):
    query = f"UPDATE email_list SET sent = true WHERE sent = false"
    await cur.execute(query)


async def send_email(recipient: str, subject: str, body: str):
    try:
        # Create an EmailMessage object
        msg = EmailMessage()
        msg["From"] = "moderator@utmclubhub"
        msg["To"] = recipient
        msg["Subject"] = subject
        msg.set_content(body)
        
        # Create an SSL context with certificate verification disabled (for testing only)
        ctx = ssl.create_default_context()
        ctx.check_hostname = False
        ctx.verify_mode = ssl.CERT_NONE

        await aiosmtplib.send(
            msg,
            hostname=SMTP_SERVER,
            port=SMTP_PORT,
            tls_context=ctx,
        )
    except Exception as e:
        print(f"Error: {e}")


async def send_all_notices():
    async with AsyncDatabase() as cur:
        cur.row_factory = dict_row

        query = f"SELECT * FROM email_list WHERE sent = false"
        rows = await cur.execute(query)
        rows = await rows.fetchall()
        for row in rows:
            await send_email(row["recipient"], row["subject"], row["body"])
            await mark_sent(cur)


if __name__ == "__main__":
    asyncio.run(send_all_notices())
