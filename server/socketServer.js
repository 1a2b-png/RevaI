import { Server } from 'socket.io';

export const EVENTS = {
  // client -> server
  LIST_ROOMS: 'list_rooms',
  CREATE_ROOM: 'create_room',
  JOIN_ROOM: 'join_room',
  LEAVE_ROOM: 'leave_room',
  DELETE_ROOM: 'delete_room',
  HEARTBEAT: 'heartbeat',

  // server -> client
  ROOMS_LIST: 'rooms_list',
  ROOM_MEMBERS: 'room_members',
  MEMBER_JOINED: 'member_joined',
  MEMBER_LEFT: 'member_left',
  ROOM_CREATED: 'room_created',
  JOIN_REJECTED: 'join_rejected',
  ROOM_DELETED: 'room_deleted',
};

const API_BASE = process.env.API_BASE || 'http://localhost:8080';

const rooms = new Map();

const groupMemberCache = new Map();
const GROUP_CACHE_TTL = 60 * 1000;

async function userInGroup(userId, groupId) {
  if (!groupId) return true;
  const key = String(groupId);
  const uid = String(userId);

  const cached = groupMemberCache.get(key);
  if (cached && cached.expires > Date.now()) {
    return cached.memberIds.has(uid);
  }

  try {
    const res = await fetch(`${API_BASE}/api/groups/${groupId}`);
    const data = await res.json();
    const ids = (data && data.data && data.data.memberIds) || [];
    const creatorId = data && data.data && data.data.creatorId;
    const memberIds = new Set(ids.map(String));
    if (creatorId != null) memberIds.add(String(creatorId));
    groupMemberCache.set(key, { memberIds, expires: Date.now() + GROUP_CACHE_TTL });
    return memberIds.has(uid);
  } catch (e) {
    console.warn('[socket] userInGroup lookup failed:', e.message);
    return false;
  }
}

const socketLocation = new Map();

const HEARTBEAT_TIMEOUT = 90 * 1000;

function serializeMember(m) {
  return {
    userId: m.userId,
    username: m.username,
    avatar: m.avatar || '',
    joinTime: m.joinTime,
  };
}

function serializeRoomSummary(room) {
  return {
    id: room.id,
    name: room.name,
    description: room.description,
    capacity: room.capacity,
    ownerId: room.ownerId ?? null,
    groupId: room.groupId ?? null,
    groupName: room.groupName ?? null,
    members: Array.from(room.members.values()).map(serializeMember),
  };
}

function serializeRoomDetail(room) {
  return {
    roomId: room.id,
    roomName: room.name,
    roomDescription: room.description,
    capacity: room.capacity,
    ownerId: room.ownerId ?? null,
    groupId: room.groupId ?? null,
    groupName: room.groupName ?? null,
    members: Array.from(room.members.values()).map(serializeMember),
  };
}

function broadcastRoomsList(io) {
  const list = Array.from(rooms.values()).map(serializeRoomSummary);
  io.emit(EVENTS.ROOMS_LIST, { rooms: list });
}

function broadcastRoomMembers(io, roomId) {
  const room = rooms.get(roomId);
  if (!room) return;
  io.to(`room:${roomId}`).emit(EVENTS.ROOM_MEMBERS, serializeRoomDetail(room));
}

function removeSocketFromRoom(io, socketId, { silent = false } = {}) {
  const loc = socketLocation.get(socketId);
  if (!loc) return;

  const { roomId, userId } = loc;
  socketLocation.delete(socketId);

  const room = rooms.get(roomId);
  if (!room) return;

  const member = room.members.get(userId);
  if (member && member.socketId === socketId) {
    room.members.delete(userId);

    if (!silent) {
      io.to(`room:${roomId}`).emit(EVENTS.MEMBER_LEFT, { roomId, userId });
      broadcastRoomMembers(io, roomId);
      broadcastRoomsList(io);
    }
  }
}

function startHeartbeatSweeper(io) {
  setInterval(() => {
    const now = Date.now();
    let changed = false;
    for (const room of rooms.values()) {
      for (const member of Array.from(room.members.values())) {
        if (now - (member.lastSeen || member.joinTime) > HEARTBEAT_TIMEOUT) {
          room.members.delete(member.userId);
          socketLocation.delete(member.socketId);
          io.to(`room:${room.id}`).emit(EVENTS.MEMBER_LEFT, {
            roomId: room.id,
            userId: member.userId,
          });
          changed = true;
        }
      }
    }
    if (changed) {
      for (const room of rooms.values()) broadcastRoomMembers(io, room.id);
      broadcastRoomsList(io);
    }
  }, 30 * 1000);
}

export function initStudyRoomSocket(httpServer, options = {}) {
  const io = new Server(httpServer, {
    cors: {
      origin: options.corsOrigin || ['http://localhost:3000', 'http://127.0.0.1:3000'],
      methods: ['GET', 'POST'],
      credentials: true,
    },
  });

  if (rooms.size === 0) {
    seedRooms();
  }

  io.on('connection', (socket) => {
    console.log('[socket] connected:', socket.id);

    socket.on(EVENTS.LIST_ROOMS, () => {
      socket.emit(EVENTS.ROOMS_LIST, {
        rooms: Array.from(rooms.values()).map(serializeRoomSummary),
      });
    });

    socket.on(EVENTS.CREATE_ROOM, (payload = {}, ack) => {
      const id = String(payload.id || Date.now());
      const room = {
        id,
        name: (payload.name || 'Untitled Room').slice(0, 60),
        description: (payload.description || '').slice(0, 200),
        capacity: Math.min(Math.max(Number(payload.capacity) || 20, 2), 50),
        ownerId: payload.ownerId ?? null,
        groupId: payload.groupId ?? null,
        groupName: payload.groupName ?? null,
        members: new Map(),
      };
      rooms.set(id, room);

      io.emit(EVENTS.ROOM_CREATED, serializeRoomSummary(room));
      broadcastRoomsList(io);

      if (typeof ack === 'function') ack({ ok: true, roomId: id });
    });

    socket.on(EVENTS.JOIN_ROOM, async (payload = {}) => {
      const roomId = String(payload.roomId);
      const userId = payload.userId;
      const username = payload.username || ('User' + userId);
      const avatar = payload.avatar || '';

      const room = rooms.get(roomId);
      if (!room) {
        socket.emit(EVENTS.ROOM_MEMBERS, {
          roomId,
          roomName: '',
          roomDescription: 'Room not found',
          capacity: 0,
          members: [],
        });
        socket.emit(EVENTS.JOIN_REJECTED, { roomId, reason: 'Room not found.' });
        return;
      }

      const alreadyIn = room.members.has(userId);

      if (room.groupId && !alreadyIn) {
        const ok = await userInGroup(userId, room.groupId);
        if (!ok) {
          socket.emit(EVENTS.JOIN_REJECTED, {
            roomId,
            reason: 'This room is for group members only.',
          });
          return;
        }
      }


      if (!alreadyIn && room.members.size >= room.capacity) {
        socket.emit(EVENTS.JOIN_REJECTED, {
          roomId,
          reason: `This room is full (${room.capacity}/${room.capacity}).`,
        });
        return;
      }

      const existing = room.members.get(userId);
      const member = existing
        ? { ...existing, socketId: socket.id, username, avatar, lastSeen: Date.now() }
        : {
            userId,
            username,
            avatar,
            joinTime: Date.now(),
            socketId: socket.id,
            lastSeen: Date.now(),
          };
      room.members.set(userId, member);

      const prev = socketLocation.get(socket.id);
      if (prev && prev.roomId !== roomId) {
        socket.leave(`room:${prev.roomId}`);
        removeSocketFromRoom(io, socket.id);
      }

      socket.join(`room:${roomId}`);
      socketLocation.set(socket.id, { roomId, userId });

      io.to(`room:${roomId}`).emit(EVENTS.MEMBER_JOINED, {
        roomId,
        member: serializeMember(member),
      });
      broadcastRoomMembers(io, roomId);
      broadcastRoomsList(io);
    });

    socket.on(EVENTS.HEARTBEAT, () => {
      const loc = socketLocation.get(socket.id);
      if (!loc) return;
      const room = rooms.get(loc.roomId);
      const member = room && room.members.get(loc.userId);
      if (member) member.lastSeen = Date.now();
    });

    socket.on(EVENTS.LEAVE_ROOM, () => {
      const loc = socketLocation.get(socket.id);
      if (loc) socket.leave(`room:${loc.roomId}`);
      removeSocketFromRoom(io, socket.id);
    });

    socket.on(EVENTS.DELETE_ROOM, (payload = {}, ack) => {
      const roomId = String(payload.roomId);
      const userId = payload.userId;

      const room = rooms.get(roomId);
      if (!room) {
        if (typeof ack === 'function') ack({ ok: false, error: 'Room not found.' });
        return;
      }
      if (room.ownerId == null || String(room.ownerId) !== String(userId)) {
        if (typeof ack === 'function') {
          ack({ ok: false, error: 'Only the creator can delete this room.' });
        }
        return;
      }

      io.to(`room:${roomId}`).emit(EVENTS.ROOM_DELETED, { roomId });
      for (const m of room.members.values()) {
        socketLocation.delete(m.socketId);
        const s = io.sockets.sockets.get(m.socketId);
        if (s) s.leave(`room:${roomId}`);
      }

      rooms.delete(roomId);
      broadcastRoomsList(io);

      if (typeof ack === 'function') ack({ ok: true });
    });

    socket.on('disconnect', (reason) => {
      console.log('[socket] disconnected:', socket.id, reason);
      removeSocketFromRoom(io, socket.id);
    });
  });

  startHeartbeatSweeper(io);
  console.log('[socket] Study room socket server initialised.');
  return io;
}

function seedRooms() {
  const demo = [
    { id: 'r1', name: 'Deep Work — Silent', description: 'No talking. Just focus.', capacity: 12 },
    { id: 'r2', name: 'Thesis Writing Group', description: 'Grind those chapters out.', capacity: 8 },
    { id: 'r3', name: 'CS Exam Prep', description: 'Algorithms & systems.', capacity: 20 },
  ];
  for (const r of demo) rooms.set(r.id, { ...r, members: new Map() });
}