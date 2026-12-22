import type { RequestError } from '../../../api/links'

export function failureMessage(error: RequestError): string {
  switch (error._tag) {
    case 'NetworkError':
      return 'O servidor não respondeu. Confira a conexão e tente de novo.'
    case 'HttpError':
    case 'UnexpectedResponse':
      return 'O servidor respondeu com erro. Tente de novo em instantes.'
  }
}
