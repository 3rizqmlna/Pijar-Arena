"""Pijar Arena v12 relay. Python 3.10+. No plaintext socket or stored messages."""
import asyncio
import argparse
import re
import ssl
import struct
import time
from collections import defaultdict

topics = defaultdict(set)
sessions = set()
pattern = re.compile(rb'pijar1d/[a-f0-9]{32}/(up|down)')


async def read_packet(reader):
    head = (await reader.readexactly(1))[0]
    size = 0
    for shift in (0, 7):
        byte = (await reader.readexactly(1))[0]
        size += (byte & 127) << shift
        if byte < 128 and size <= 8192:
            return head, await reader.readexactly(size)
    raise ValueError()


def require(valid):
    if not valid:
        raise ValueError()


async def handle(r, w):
    topic = None
    try:
        require(len(sessions) < 128)
        sessions.add(w)
        kind, b = await asyncio.wait_for(read_packet(r), 6)
        require(kind == 16 and b[:12] == bytes.fromhex("00044D515454040200140017"))
        require(re.fullmatch(rb'PA1D[A-HJ-NP-Z2-9]{19}', b[12:]))
        w.write(bytes.fromhex("20020000"))
        kind, b = await asyncio.wait_for(read_packet(r), 6)
        require(kind == 130 and b[:2] == b'\0\1' and b[-1] == 0)
        name = b[4:-1]
        require(struct.unpack('!H', b[2:4])[0] == len(name) and pattern.fullmatch(name))
        topic = name
        require(len(topics[topic]) < 16)
        topics[topic].add(w)
        dest = topic.rsplit(b'/', 1)[0] + (b'/down' if topic.endswith(b'/up') else b'/up')
        prefix = struct.pack('!H', len(dest)) + dest
        w.write(bytes.fromhex("9003000100"))
        token, stamp = 110, time.monotonic()
        while True:
            kind, b = await asyncio.wait_for(read_packet(r), 19)
            now = time.monotonic()
            token = min(token + 65 * (now-stamp), 110) - 1
            stamp = now
            require(token >= 0)
            if kind == 192 and not b:
                w.write(b'\xd0\x00')
            else:
                require(kind == 48 and b.startswith(prefix) and 29 <= len(b)-len(prefix) <= 7000)
                length = len(b)
                packet = b'0' + (bytes([length]) if length < 128 else bytes([128 | (length & 127), length >> 7])) + b
                for other in tuple(topics.get(dest, ())):
                    if other.is_closing():
                        continue
                    if other.transport.get_write_buffer_size() > 131072:
                        other.close()
                    else:
                        other.write(packet)
            await asyncio.wait_for(w.drain(), 3)
    except (OSError, asyncio.IncompleteReadError, asyncio.TimeoutError, ValueError, ConnectionError):
        pass
    finally:
        sessions.discard(w)
        if topic is not None and topic in topics:
            topics[topic].discard(w)
            if not topics[topic]:
                del topics[topic]
        w.close()


async def main():
    p = argparse.ArgumentParser()
    p.add_argument('--host', default='127.0.0.1')
    p.add_argument('--port', default=8883, type=int)
    p.add_argument('--cert', required=True)
    p.add_argument('--key', required=True)
    args = p.parse_args()
    tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    tls.minimum_version = ssl.TLSVersion.TLSv1_2
    tls.load_cert_chain(args.cert, args.key)
    server = await asyncio.start_server(handle, args.host, args.port, ssl=tls,
                                        ssl_handshake_timeout=6, limit=32768)
    print(server.sockets[0].getsockname()[1], flush=True)
    async with server:
        await server.serve_forever()


if __name__ == '__main__':
    try:
        asyncio.run(main())
    except KeyboardInterrupt:
        pass
