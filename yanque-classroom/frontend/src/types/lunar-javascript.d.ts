/** lunar-javascript 没有内置 TypeScript 声明，这里只描述课表用到的最小公开接口。 */
declare module 'lunar-javascript' {
  export interface LunarDate {
    getFestivals(): string[]
    getJieQi(): string
  }

  export interface SolarDate {
    getFestivals(): string[]
    getLunar(): LunarDate
  }

  export const Solar: {
    fromYmd(year: number, month: number, day: number): SolarDate
  }
}
