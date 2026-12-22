import { describe, expect, it } from 'vitest';
import { resolveApiBaseUrl } from './api-base';

describe('resolveApiBaseUrl', () => {
  it('utilise le chemin relatif dans le navigateur', () => {
    expect(resolveApiBaseUrl()).toBe('');
  });
});
