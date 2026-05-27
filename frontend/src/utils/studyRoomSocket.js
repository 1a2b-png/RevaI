import { io } from 'socket.io-client';

const SOCKET_URL =
  (import.meta.env && import.meta.env.VITE_SOCKET_URL) || 'http://localhost:3001';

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

class StudyRoomSocket {
  constructor() {
    this.socket = null;
    this.heartbeatTimer = null;
    this._pendingListeners = [];
  }

  _ensure() {
    if (this.socket) return this.socket;
    this.socket = io(SOCKET_URL, {
      transports: ['websocket', 'polling'],
      reconnection: true,
      reconnectionAttempts: Infinity,
      reconnectionDelay: 1000,
    });

    this.socket.on('connect', () => {
      console.log('[studyRoomSocket] connected', this.socket.id);
    });
    this.socket.on('connect_error', (err) => {
      console.warn('[studyRoomSocket] connect_error:', err.message);
    });

    for (const { event, handler } of this._pendingListeners) {
      this.socket.on(event, handler);
    }
    this._pendingListeners = [];

    return this.socket;
  }

  on(event, handler) {
    if (this.socket) this.socket.on(event, handler);
    else {
      this._ensure();
      this.socket.on(event, handler);
    }
  }

  off(event, handler) {
    if (this.socket) this.socket.off(event, handler);
  }

  listRooms() {
    this._ensure().emit(EVENTS.LIST_ROOMS);
  }

  createRoom({ name, description, capacity, ownerId, groupId, groupName }, cb) {
    this._ensure().emit(
      EVENTS.CREATE_ROOM,
      { name, description, capacity, ownerId, groupId, groupName },
      (res) => {
        if (cb) cb(res);
      }
    );
  }

  deleteRoom(roomId, userId, cb) {
    this._ensure().emit(
      EVENTS.DELETE_ROOM,
      { roomId, userId },
      (res) => {
        if (cb) cb(res);
      }
    );
  }

  joinRoom(roomId, user) {
    const u =
      typeof user === 'object' && user !== null
        ? user
        : { userId: user };

    this._ensure().emit(EVENTS.JOIN_ROOM, {
      roomId,
      userId: u.userId,
      username: u.username,
      avatar: u.avatar,
    });

    this._startHeartbeat();
  }

  leaveRoom() {
    if (this.socket) this.socket.emit(EVENTS.LEAVE_ROOM);
    this._stopHeartbeat();
  }

  _startHeartbeat() {
    this._stopHeartbeat();
    this.heartbeatTimer = setInterval(() => {
      if (this.socket && this.socket.connected) {
        this.socket.emit(EVENTS.HEARTBEAT);
      }
    }, 30 * 1000);
  }

  _stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer);
      this.heartbeatTimer = null;
    }
  }
}

const studyRoomSocket = new StudyRoomSocket();
export default studyRoomSocket;
