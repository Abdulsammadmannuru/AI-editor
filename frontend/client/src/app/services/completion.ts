import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

interface CompletionRequest {
  codeContext: string;
  cursorPosition: number;
}

interface CompletionResponse {
  completions: string[];
}

@Injectable({
  providedIn: 'root'
})
export class CompletionService {
  private apiUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) {}

  getCompletions(codeContext: string, cursorPosition: number): Observable<CompletionResponse> {
    const request: CompletionRequest = {
      codeContext,
      cursorPosition
    };
    return this.http.post<CompletionResponse>(`${this.apiUrl}/complete`, request);
  }
}