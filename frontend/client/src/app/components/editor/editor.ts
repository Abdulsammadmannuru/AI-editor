import { Component, OnInit, OnDestroy } from '@angular/core';
import { EditorView, basicSetup } from 'codemirror';
import { javascript } from '@codemirror/lang-javascript';
import { autocompletion, CompletionContext, CompletionResult } from '@codemirror/autocomplete';
import * as Y from 'yjs';
import { yCollab } from 'y-codemirror.next';
import { WebSocketService } from '../../services/websocket';
import { CompletionService } from '../../services/completion';
import { ActivatedRoute } from '@angular/router';

@Component({
  selector: 'app-editor',
  template: `
    <div class="editor-container">
      <h2>Room: {{ roomId }}</h2>
      <div #editorElement></div>
    </div>
  `,
  styles: [`
    .editor-container {
      padding: 20px;
    }
  `]
})
export class EditorComponent implements OnInit, OnDestroy {
  roomId: string = '';
  private editorView!: EditorView;
  private yDoc!: Y.Doc;
  private yText!: Y.Text;

  constructor(
    private wsService: WebSocketService,
    private completionService: CompletionService,
    private route: ActivatedRoute
  ) {}

  async ngOnInit() {
    this.roomId = this.route.snapshot.queryParams['room'] || 'default';
    
    // Initialize Yjs
    this.yDoc = new Y.Doc();
    this.yText = this.yDoc.getText('codemirror');

    // Connect to WebSocket
    await this.wsService.connect();

    // Initialize CodeMirror
    this.initializeEditor();

    // Set up Yjs sync
    this.setupYjsSync();
  }

  private initializeEditor() {
    const geminiCompletion = async (context: CompletionContext): Promise<CompletionResult | null> => {
      const code = context.state.doc.toString();
      const cursor = context.pos;

      try {
        const response = await this.completionService
          .getCompletions(code, cursor)
          .toPromise();

        if (!response || !response.completions || response.completions.length === 0) {
          return null;
        }

        return {
          from: cursor,
          options: response.completions.map((completion: any) => ({
            label: completion,
            type: 'text',
            apply: completion
          }))
        };
      } catch (error) {
        console.error('Completion error:', error);
        return null;
      }
    };

    this.editorView = new EditorView({
      extensions: [
        basicSetup,
        javascript(),
        yCollab(this.yText, null), // null for awareness, you can add WebSocket awareness
        autocompletion({
          override: [geminiCompletion]
        })
      ],
      parent: document.querySelector('#editorElement')!
    });
  }

  private setupYjsSync() {
    // Subscribe to room updates
    this.wsService.subscribeToRoom(this.roomId, (update) => {
      const updateArray = new Uint8Array(update.update);
      Y.applyUpdate(this.yDoc, updateArray);
    });

    // Send local updates to server
    this.yDoc.on('update', (update: Uint8Array) => {
      this.wsService.sendUpdate(this.roomId, {
        roomId: this.roomId,
        update: Array.from(update),
        userId: this.getUserId()
      });
    });
  }

  private getUserId(): string {
    let userId = localStorage.getItem('userId');
    if (!userId) {
      userId = 'user-' + Math.random().toString(36).substr(2, 9);
      localStorage.setItem('userId', userId);
    }
    return userId;
  }

  ngOnDestroy() {
    this.editorView?.destroy();
    this.wsService.disconnect();
  }
}