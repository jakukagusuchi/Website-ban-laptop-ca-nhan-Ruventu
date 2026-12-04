import { createContext } from 'react';
import type useQaTypography from './useQaTypography';

const FontPreferenceContext = createContext<ReturnType<typeof useQaTypography> | null>(null);

export default FontPreferenceContext;
