import { Injectable } from '@angular/core';
import { Client, Message } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { BehaviorSubject, Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class WebSocketService {
  private client: Client;
  private connected = new BehaviorSubject<boolean>(false);

  constructor() {
    this.client = new Client({
      webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
      debug: (str) => console.log(str),
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
    });

    this.client.onConnect = () => {
      this.connected.next(true);
    };

    this.client.onDisconnect = () => {
      this.connected.next(false);
    };
  }

  connect(): Promise<void> {
    return new Promise((resolve, reject) => {
      this.client.activate();
      const subscription = this.connected.subscribe(isConnected => {
        if (isConnected) {
          subscription.unsubscribe();
          resolve();
        }
      });
    });
  }

  subscribeToRoom(roomId: string, callback: (message: any) => void) {
    return this.client.subscribe(`/topic/room/${roomId}`, (message: Message) => {
      callback(JSON.parse(message.body));
    });
  }

  sendUpdate(roomId: string, update: any) {
    this.client.publish({
      destination: `/app/room/${roomId}/update`,
      body: JSON.stringify(update)
    });
  }

  disconnect() {
    this.client.deactivate();
  }
}