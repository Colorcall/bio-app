import { defineStore } from 'pinia'

interface SpeciesState {
  plants: any[]
  animals: any[]
  fungi: any[]
}

export const useSpeciesStore = defineStore('species', {
  state: (): SpeciesState => ({
    plants: [],
    animals: [],
    fungi: []
  }),
  actions: {
    setPlants(list: any[]) { this.plants = list },
    setAnimals(list: any[]) { this.animals = list },
    setFungi(list: any[]) { this.fungi = list }
  }
})
